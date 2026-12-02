package com.example.printershop.integration;

import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.ShippingQuote;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component

public class HttpShippingApi implements ShippingApi {
    private final RestClient client;

    public HttpShippingApi(@Value("${shop.remote.shipping-url}") String baseUrl,
                           @Value("${shop.remote.timeout-ms:5000}") long timeoutMs) {
        this.client = RemoteClients.create(baseUrl, timeoutMs);
    }

    @Override

    public ShippingQuote quote(OrderResponse order) {
        ShippingQuote quote = client.post()
                .uri("/quotes")
                .body(order)
                .retrieve()
                .body(ShippingQuote.class);

        if (quote == null) {
            throw new IllegalStateException("shipping-service returned an empty body");
        }
        return quote;
    }
}
