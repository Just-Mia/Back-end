package com.example.printershop.report;

import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.domain.dto.OrderRow;
import com.example.printershop.domain.model.StoredDocument;
import com.example.printershop.repository.OrderRepository;
import com.example.printershop.repository.StoredDocumentRepository;
import com.example.printershop.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    private final OrderService orderService = mock(OrderService.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final StoredDocumentRepository storedDocuments = mock(StoredDocumentRepository.class);
    private final OrderDocuments documents = mock(OrderDocuments.class);
    private final ReportTemplates templates = mock(ReportTemplates.class);
    private final HtmlPdfRenderer renderer = mock(HtmlPdfRenderer.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
    private final ReportProperties properties = new ReportProperties("Europe/Kyiv", 2, 2, 1, "f.ttf", "b.ttf");
    private final byte[] pdf = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);

    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(orderService, orderRepository, storedDocuments, documents, templates, renderer,
                new ReportFormats(properties), properties, clock);
    }

    private OrderResponse order() {
        return new OrderResponse(5, "customer", OffsetDateTime.parse("2026-11-28T10:00:00Z"),
                List.of(new OrderItemResponse(1, "Принтер", 1)));
    }

    @Test
    @DisplayName("звіт зі записами понад ліміт повертає помилку ")
    void rejectsListLargerThanLimit() {
        when(orderRepository.count()).thenReturn(3L);

        assertThatThrownBy(() -> service.ordersPdf())
                .isInstanceOf(ReportException.class)
                .hasMessageContaining("(3)")
                .hasMessageContaining("(2)")
                .extracting(e -> ((ReportException) e).getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        verify(renderer, never()).render(anyString());
    }

    @Test
    @DisplayName("CSV пишеться сторінками")
    void csvIsStreamedPageByPage() {
        OffsetDateTime created = OffsetDateTime.parse("2026-11-28T10:00:00Z");
        when(orderRepository.findOrderRows(eq(0), any(Pageable.class))).thenReturn(List.of(
                new OrderRow(1, "=cmd", created, 2L, 5L),
                new OrderRow(2, "a;b", created, 1L, 1L)));
        when(orderRepository.findOrderRows(eq(2), any(Pageable.class))).thenReturn(List.of(
                new OrderRow(3, "customer", created, 1L, 4L)));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        service.ordersCsv(() -> out);

        String csv = out.toString(StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFid;customer;created_at;positions;units\r\n");
        assertThat(csv).contains("1;'=cmd;28.11.2026 12:00;2;5\r\n");
        assertThat(csv).contains("2;\"a;b\";28.11.2026 12:00;1;1\r\n");
        assertThat(csv).contains("3;customer;28.11.2026 12:00;1;4\r\n");
    }

    @Test
    @DisplayName("підтвердження генерується  раз і зберігається")
    void confirmationIsGeneratedOnceAndThenReturnedFromStorage() {
        when(orderService.getOrder(5, "customer", false)).thenReturn(order());
        when(storedDocuments.findByDocumentTypeAndOrderId(ReportService.CONFIRMATION, 5))
                .thenReturn(Optional.empty());
        when(documents.invoice(any())).thenReturn(mock(InvoiceView.class));
        when(templates.render(eq("confirmation.ftlh"), any())).thenReturn("<html/>");
        when(renderer.render("<html/>")).thenReturn(pdf);

        PdfDocument first = service.confirmation(5, "customer", false);

        assertThat(first.stored()).isFalse();
        verify(storedDocuments).saveAndFlush(any(StoredDocument.class));

        StoredDocument stored = new StoredDocument(ReportService.CONFIRMATION, 5, pdf, first.sha256(),
                OffsetDateTime.now(clock));
        when(storedDocuments.findByDocumentTypeAndOrderId(ReportService.CONFIRMATION, 5))
                .thenReturn(Optional.of(stored));

        PdfDocument second = service.confirmation(5, "customer", false);

        assertThat(second.stored()).isTrue();
        assertThat(second.content()).isEqualTo(pdf);
        assertThat(second.sha256()).isEqualTo(first.sha256());
        verify(renderer, times(1)).render(anyString());
    }

    @Test
    @DisplayName("помилка  нічого не зберігає ")
    void renderFailureStoresNothing() {
        when(orderService.getOrder(5, "customer", false)).thenReturn(order());
        when(storedDocuments.findByDocumentTypeAndOrderId(ReportService.CONFIRMATION, 5))
                .thenReturn(Optional.empty());
        when(documents.invoice(any())).thenReturn(mock(InvoiceView.class));
        when(templates.render(anyString(), any())).thenReturn("<html/>");
        when(renderer.render(anyString())).thenThrow(new ReportException(HttpStatus.INTERNAL_SERVER_ERROR, "fail"));

        assertThatThrownBy(() -> service.confirmation(5, "customer", false)).isInstanceOf(ReportException.class);

        verify(storedDocuments, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("екранування CSV комірок")
    void escapesCsvCells() {
        assertThat(ReportService.csvCell("plain")).isEqualTo("plain");
        assertThat(ReportService.csvCell("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(ReportService.csvCell("@user")).isEqualTo("'@user");
        assertThat(ReportService.csvCell(null)).isEmpty();
    }
}
