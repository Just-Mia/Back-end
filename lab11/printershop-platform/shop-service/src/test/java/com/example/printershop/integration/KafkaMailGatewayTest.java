package com.example.printershop.integration;

import com.example.printershop.common.event.Topics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KafkaMailGatewayTest {

    private KafkaTemplate<String, String> kafkaTemplate;
    private KafkaMailGateway gateway;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {

        kafkaTemplate = mock(KafkaTemplate.class);
        gateway = new KafkaMailGateway(kafkaTemplate, JsonMapper.builder().build(), 1000);

    }

    @Test
    @DisplayName("лист публікується в топік mail-requests з адресатом як ключем")

    void publishesMailRequest() {

        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));

        gateway.send("customer", "Hello", "Body");

        verify(kafkaTemplate).send(eq(Topics.MAIL_REQUESTS), eq("customer"), contains("\"subject\":\"Hello\""));

    }

    @Test
    @DisplayName("брокер не прийняв повідомлення виняток ")

    void brokerFailureIsPropagated() {

        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        assertThatThrownBy(() -> gateway.send("customer", "Hello", "Body"))
                .isInstanceOf(IllegalStateException.class);


    }
}
