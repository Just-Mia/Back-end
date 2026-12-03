package com.example.printershop.report;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shop.reports")
public record ReportProperties(String zone, int maxRows, int pageSize, int maxConcurrent,
                               String fontRegular, String fontBold) {
}
