package com.example.printershop.report;

import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.StringWriter;
import java.util.Locale;
import java.util.Map;

@Component
public class ReportTemplates {
    private static final String BASE_PATH = "/reports/templates";

    private final Configuration configuration;

    public ReportTemplates() {
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
        cfg.setClassForTemplateLoading(ReportTemplates.class, BASE_PATH);
        cfg.setDefaultEncoding("UTF-8");
        cfg.setLocale(Locale.forLanguageTag("uk-UA"));
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setLogTemplateExceptions(false);
        cfg.setWrapUncheckedExceptions(true);
        cfg.setFallbackOnNullLoopVariable(false);
        this.configuration = cfg;
    }

    public String render(String templateName, Object model) {
        try {
            Template template = configuration.getTemplate(templateName);
            StringWriter writer = new StringWriter();
            template.process(Map.of("doc", model), writer);
            return writer.toString();
        } catch (Exception e) {
            throw new ReportException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Не вдалося сформувати документ: помилка шаблону", e);
        }
    }
}
