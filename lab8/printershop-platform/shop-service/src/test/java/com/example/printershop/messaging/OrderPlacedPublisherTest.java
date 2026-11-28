package com.example.printershop.messaging;

import com.example.printershop.common.event.OrderPlaced;
import com.example.printershop.common.event.Topics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import javax.sql.DataSource;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;



@SpringJUnitConfig(OrderPlacedPublisherTest.Config.class)


class OrderPlacedPublisherTest {

    private static final OrderPlaced EVENT = new OrderPlaced("event-1", 7, "customer", 2);


    @Configuration
    @EnableTransactionManagement



    @Import(OrderPlacedPublisher.class)
    static class Config {

        @Bean
        DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:publisher-test;DB_CLOSE_DELAY=-1");
        }

        @Bean
        PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        @Bean
        TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
            return new TransactionTemplate(transactionManager);
        }


        @Bean
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafkaTemplate() {
            return mock(KafkaTemplate.class);
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }



    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;



    @BeforeEach
    void setUp() {
        reset(kafkaTemplate);
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(new CompletableFuture<>());
    }


    @Test
    @DisplayName("подія йде в брокер лише після коміту")

    void eventIsPublishedAfterCommit() {
        transaction.executeWithoutResult(status -> {
            events.publishEvent(EVENT);
            verifyNoInteractions(kafkaTemplate);
        });

        verify(kafkaTemplate).send(eq(Topics.ORDER_PLACED), eq("7"), contains("\"orderId\":7"));
    }

    @Test
    @DisplayName("відкат транзакції setRollbackOnly")
    void rollbackOnlyPublishesNothing() {
        transaction.executeWithoutResult(status -> {
            events.publishEvent(EVENT);
            status.setRollbackOnly();
        });

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    @DisplayName("помилка в дії відкат ")

    void failureRollsBackAndPublishesNothing() {
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            events.publishEvent(EVENT);
            throw new IllegalStateException("business failure");
        })).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    @DisplayName("недоступний брокер не ламає вже зафіксовану дію")

    void brokerFailureDoesNotBreakTheCommittedAction() {
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenThrow(new IllegalStateException("broker down"));

        assertThatCode(() -> transaction.executeWithoutResult(status -> events.publishEvent(EVENT)))
                .doesNotThrowAnyException();


    }
}
