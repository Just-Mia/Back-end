package com.example.printershop.integration;

import com.example.printershop.common.dto.OrderResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component

public class HttpPdfRenderer implements PdfRenderer {

    private final RestClient client;

    public HttpPdfRenderer(@Value("${shop.remote.invoice-url}") String baseUrl,
                           @Value("${shop.remote.timeout-ms:5000}") long timeoutMs) {
        this.client = RemoteClients.create(baseUrl, timeoutMs);
    }


    @Override
    public byte[] render(OrderResponse order) {
        byte[] pdf = client.post()
                .uri("/invoices")
                .body(order)
                .retrieve()
                .body(byte[].class);
        if (pdf == null) {

            throw new IllegalStateException("invoice-service returned an empty body");

        }
        return pdf;

    }
}
