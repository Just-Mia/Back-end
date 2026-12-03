package com.example.printershop.report;

import com.openhtmltopdf.extend.FSSupplier;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.awt.Font;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
public class HtmlPdfRenderer {
    private static final String FAMILY = "Noto Sans";
    private static final String SAMPLE = "АБВГҐДЕЄЖЗИІЇЙКЛМНОПРСТУФХЦЧШЩЬЮЯабвгґдеєжзиіїйклмнопрстуфхцчшщьюя";
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final ReportProperties properties;

    public HtmlPdfRenderer(ReportProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void verifyFonts() {
        verifyFont(properties.fontRegular());
        verifyFont(properties.fontBold());
    }

    private void verifyFont(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("Report font is missing on classpath: " + path);
        }
        try (InputStream in = resource.getInputStream()) {
            Font font = Font.createFont(Font.TRUETYPE_FONT, in);
            int missing = font.canDisplayUpTo(SAMPLE);
            if (missing >= 0) {
                throw new IllegalStateException("Report font " + path + " has no glyph for '"
                        + SAMPLE.charAt(missing) + "'");
            }
            log.info("Report font {} verified: {}", path, font.getFontName());
        } catch (Exception e) {
            if (e instanceof IllegalStateException state) {
                throw state;
            }
            throw new IllegalStateException("Report font cannot be loaded: " + path, e);
        }
    }

    public byte[] render(String html) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useFont(supplier(properties.fontRegular()), FAMILY, 400,
                    BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(supplier(properties.fontBold()), FAMILY, 700,
                    BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
        } catch (Exception e) {
            throw new ReportException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Не вдалося сформувати документ: помилка рендерингу PDF", e);
        }
        byte[] pdf = out.toByteArray();
        if (!startsWithMagic(pdf)) {
            throw new ReportException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Не вдалося сформувати документ: порожній результат рендерингу");
        }
        return pdf;
    }

    private static FSSupplier<InputStream> supplier(String path) {
        return () -> {
            try {
                return new ClassPathResource(path).getInputStream();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        };
    }

    private static boolean startsWithMagic(byte[] pdf) {
        if (pdf.length < PDF_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC.length; i++) {
            if (pdf[i] != PDF_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }
}
