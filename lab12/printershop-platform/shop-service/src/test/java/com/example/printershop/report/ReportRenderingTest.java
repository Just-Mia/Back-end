package com.example.printershop.report;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportRenderingTest {

    private static final String REGULAR = "reports/fonts/NotoSans-Regular.ttf";
    private static final String BOLD = "reports/fonts/NotoSans-Bold.ttf";

    private final ReportProperties properties = new ReportProperties("Europe/Kyiv", 1000, 100, 2, REGULAR, BOLD);
    private final ReportTemplates templates = new ReportTemplates();
    private final HtmlPdfRenderer renderer = new HtmlPdfRenderer(properties);

    private String text(byte[] pdf, int[] pages) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            pages[0] = document.getNumberOfPages();
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    @DisplayName("Шрифти з Unicode-покриттям перевіряються на старті")
    void fontsAreVerified() {
        renderer.verifyFonts();
    }

    @Test
    @DisplayName("Відсутній шрифт зупиняє старт")
    void missingFontFailsStartup() {
        HtmlPdfRenderer broken = new HtmlPdfRenderer(
                new ReportProperties("Europe/Kyiv", 10, 5, 2, "reports/fonts/missing.ttf", BOLD));

        assertThatThrownBy(broken::verifyFonts).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("текст читається у PDF")
    void invoiceContainsUkrainianText() throws IOException {
        InvoiceView view = new InvoiceView("7", "28.11.2026 23:30", "29.11.2026 12:00", "Europe/Kyiv", "customer",
                "UAH", List.of(new InvoiceLineView("1", "Принтер", "2", "1 000,00", "2 000,00")),
                "2 000,00", "10", "-200,00", "1 800,00");

        byte[] pdf = renderer.render(templates.render("invoice.ftlh", view));

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        int[] pages = new int[1];
        String text = text(pdf, pages);
        assertThat(text).contains("Рахунок").contains("Принтер").contains("До сплати");
    }

    @Test
    @DisplayName("список займає кілька сторінок     заголовок таблиці повторюється")
    void longListRepeatsTableHeader() throws IOException {
        List<OrderRowView> rows = new ArrayList<>();
        for (int i = 1; i <= 150; i++) {
            rows.add(new OrderRowView(String.valueOf(i), "customer" + i, "28.11.2026 12:00", "2", "5"));
        }
        OrderListView view = new OrderListView("29.11.2026 12:00", "Europe/Kyiv", "150", rows);

        byte[] pdf = renderer.render(templates.render("orders.ftlh", view));

        int[] pages = new int[1];
        String text = text(pdf, pages);
        assertThat(pages[0]).isGreaterThan(1);
        assertThat(text.split("Клієнт", -1).length - 1).isGreaterThan(1);
        assertThat(text).contains("Сторінка");
    }

    @Test
    @DisplayName("помилка шаблону дає виняток")
    void templateErrorRaisesException() {
        assertThatThrownBy(() -> templates.render("invoice.ftlh", "wrong model"))
                .isInstanceOf(ReportException.class);
        assertThatThrownBy(() -> templates.render("missing.ftlh", "x"))
                .isInstanceOf(ReportException.class);
    }

    @Test
    @DisplayName("некоректний HTML дає виняток")
    void brokenHtmlRaisesException() {
        assertThatThrownBy(() -> renderer.render("<html><body><p>unclosed"))
                .isInstanceOf(ReportException.class);
    }
}
