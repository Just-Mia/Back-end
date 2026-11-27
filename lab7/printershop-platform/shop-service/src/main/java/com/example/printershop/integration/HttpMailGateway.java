package com.example.printershop.integration;

import com.example.printershop.common.dto.MailMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;


@Slf4j
@Component

public class HttpMailGateway implements MailGateway {

    private final RestClient client;

    public HttpMailGateway(@Value("${shop.remote.notification-url}") String baseUrl,
                           @Value("${shop.remote.timeout-ms:5000}") long timeoutMs) {
        this.client = RemoteClients.create(baseUrl, timeoutMs);
    }

    @Override
    public void send(String to, String subject, String body) {
        client.post()
                .uri("/notifications")
                .body(new MailMessage(to, subject, body))
                .retrieve()
                .toBodilessEntity();
        log.info("[Mail] '{}' handed over to notification-service for {}", subject, to);
    }
}
