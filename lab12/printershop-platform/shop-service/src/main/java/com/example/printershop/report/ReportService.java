package com.example.printershop.report;

import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.domain.dto.OrderRow;
import com.example.printershop.domain.model.StoredDocument;
import com.example.printershop.repository.OrderRepository;
import com.example.printershop.repository.StoredDocumentRepository;
import com.example.printershop.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Semaphore;

@Slf4j
@Service
public class ReportService {
    public static final String CONFIRMATION = "ORDER_CONFIRMATION";
    private static final String CSV_HEADER = "id;customer;created_at;positions;units\r\n";

    @FunctionalInterface
    public interface CsvSink {
        OutputStream open() throws IOException;
    }

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final StoredDocumentRepository storedDocuments;
    private final OrderDocuments documents;
    private final ReportTemplates templates;
    private final HtmlPdfRenderer renderer;
    private final ReportFormats formats;
    private final ReportProperties properties;
    private final Clock clock;
    private final Semaphore permits;

    public ReportService(OrderService orderService, OrderRepository orderRepository,
                         StoredDocumentRepository storedDocuments, OrderDocuments documents,
                         ReportTemplates templates, HtmlPdfRenderer renderer, ReportFormats formats,
                         ReportProperties properties, Clock clock) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.storedDocuments = storedDocuments;
        this.documents = documents;
        this.templates = templates;
        this.renderer = renderer;
        this.formats = formats;
        this.properties = properties;
        this.clock = clock;
        this.permits = new Semaphore(properties.maxConcurrent());
    }

    public PdfDocument invoice(Integer orderId, String username, boolean admin) {
        OrderResponse order = orderService.getOrder(orderId, username, admin);
        byte[] pdf = renderPdf("invoice.ftlh", documents.invoice(order));
        return new PdfDocument(pdf, sha256(pdf), false);
    }

    public PdfDocument confirmation(Integer orderId, String username, boolean admin) {
        OrderResponse order = orderService.getOrder(orderId, username, admin);
        StoredDocument existing = storedDocuments.findByDocumentTypeAndOrderId(CONFIRMATION, orderId).orElse(null);
        if (existing != null) {
            log.info("Report confirmation of order {} returned from storage (sha256={})", orderId, existing.getSha256());
            return new PdfDocument(existing.getContent(), existing.getSha256(), true);
        }
        byte[] pdf = renderPdf("confirmation.ftlh", documents.invoice(order));
        String hash = sha256(pdf);
        try {
            storedDocuments.saveAndFlush(
                    new StoredDocument(CONFIRMATION, orderId, pdf, hash, OffsetDateTime.now(clock)));
        } catch (DataIntegrityViolationException e) {
            StoredDocument concurrent = storedDocuments.findByDocumentTypeAndOrderId(CONFIRMATION, orderId)
                    .orElseThrow(() -> new ReportException(HttpStatus.INTERNAL_SERVER_ERROR,
                            "Не вдалося зберегти документ", e));
            return new PdfDocument(concurrent.getContent(), concurrent.getSha256(), true);
        }
        log.info("Report confirmation of order {} generated and stored (sha256={})", orderId, hash);
        return new PdfDocument(pdf, hash, false);
    }

    public PdfDocument ordersPdf() {
        long total = orderRepository.count();
        if (total > properties.maxRows()) {
            throw tooLarge(total);
        }
        List<OrderRowView> rows = new ArrayList<>();
        int afterId = 0;
        while (true) {
            List<OrderRow> page = nextPage(afterId);
            for (OrderRow row : page) {
                if (rows.size() >= properties.maxRows()) {
                    throw tooLarge(rows.size() + 1L);
                }
                rows.add(toView(row));
            }
            if (page.size() < properties.pageSize()) {
                break;
            }
            afterId = page.get(page.size() - 1).id();
        }
        OrderListView view = new OrderListView(formats.dateTime(OffsetDateTime.now(clock)), formats.zoneId(),
                String.valueOf(rows.size()), rows);
        byte[] pdf = renderPdf("orders.ftlh", view);
        return new PdfDocument(pdf, sha256(pdf), false);
    }

    public void ordersCsv(CsvSink sink) {
        acquire();
        try {
            int afterId = 0;
            List<OrderRow> page = nextPage(afterId);
            Writer writer = new BufferedWriter(new OutputStreamWriter(sink.open(), StandardCharsets.UTF_8));
            writer.write('\uFEFF');
            writer.write(CSV_HEADER);
            while (true) {
                for (OrderRow row : page) {
                    writer.write(csvLine(row));
                }
                writer.flush();
                if (page.size() < properties.pageSize()) {
                    break;
                }
                afterId = page.get(page.size() - 1).id();
                page = nextPage(afterId);
            }
        } catch (IOException e) {
            log.warn("Report CSV export interrupted: {}", e.getMessage());
        } finally {
            permits.release();
        }
    }

    private List<OrderRow> nextPage(int afterId) {
        return orderRepository.findOrderRows(afterId, PageRequest.ofSize(properties.pageSize()));
    }

    private OrderRowView toView(OrderRow row) {
        return new OrderRowView(String.valueOf(row.id()), row.customerUsername(), formats.dateTime(row.createdAt()),
                String.valueOf(row.positions()), String.valueOf(row.units()));
    }

    private String csvLine(OrderRow row) {
        return row.id() + ";" + csvCell(row.customerUsername()) + ";" + csvCell(formats.dateTime(row.createdAt()))
                + ";" + row.positions() + ";" + row.units() + "\r\n";
    }

    static String csvCell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.contains(";") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private byte[] renderPdf(String template, Object model) {
        acquire();
        try {
            return renderer.render(templates.render(template, model));
        } finally {
            permits.release();
        }
    }

    private void acquire() {
        if (!permits.tryAcquire()) {
            throw new ReportException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Сервіс формування звітів зараз зайнятий, спробуйте пізніше");
        }
    }

    private ReportException tooLarge(long count) {
        return new ReportException(HttpStatus.UNPROCESSABLE_ENTITY,
                "Кількість замовлень (" + count + ") перевищує ліміт PDF-звіту (" + properties.maxRows()
                        + "). Скористайтеся експортом у CSV або збільште shop.reports.max-rows");
    }

    static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
