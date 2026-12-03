package com.example.printershop.catalogclient;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("shop.pricing")

public record CatalogProperties(
        @DefaultValue("http") Client client,
        @DefaultValue("http://localhost:8085") String restUrl,
        @DefaultValue("localhost:9085") String grpcTarget,
        long connectTimeoutMs,
        long readTimeoutMs,
        long grpcDeadlineMs) {

    public enum Client {
        HTTP, GRPC
    }
}
