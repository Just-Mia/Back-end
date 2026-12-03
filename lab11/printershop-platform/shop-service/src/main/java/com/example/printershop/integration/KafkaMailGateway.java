package com.example.printershop.integration;

import com.example.printershop.common.event.MailRequested;
import com.example.printershop.common.event.Topics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component

public class KafkaMailGateway implements MailGateway {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final long timeoutMs;

    public KafkaMailGateway(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper,
                            @Value("${shop.messaging.send-timeout-ms:5000}") long timeoutMs) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.timeoutMs = timeoutMs;
    }


    @Override
    public void send(String to, String subject, String body) {
        MailRequested event = new MailRequested(UUID.randomUUID().toString(), to, subject, body);
        String payload = jsonMapper.writeValueAsString(event);
        try {
            kafkaTemplate.send(Topics.MAIL_REQUESTS, to, payload).get(timeoutMs, TimeUnit.MILLISECONDS);
            log.info("Mail '{}' for {} published to topic {}", subject, to, Topics.MAIL_REQUESTS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing a mail request", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("The broker did not accept the mail request", e);
        }
    }
}
