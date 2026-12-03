package com.example.printershop.importer;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shop.import")
public record ImportProperties(String directory, int chunkSize, int skipLimit, String identity) {
}
