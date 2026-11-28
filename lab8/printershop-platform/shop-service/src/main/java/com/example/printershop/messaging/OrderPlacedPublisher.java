package com.example.printershop.messaging;

import com.example.printershop.common.event.OrderPlaced;
import com.example.printershop.common.event.Topics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor


public class OrderPlacedPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;


    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlaced event) {
        try {
            String payload = jsonMapper.writeValueAsString(event);
            kafkaTemplate.send(Topics.ORDER_PLACED, String.valueOf(event.orderId()), payload)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Kafka could not publish {}: {}", event, error.toString());
                        } else {
                            log.info("Kafka published {} to partition {} at offset {}", event,
                                    result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                        }
                    });
        } catch (RuntimeException e) {
            log.error("Kafka could not publish {}", event, e);
        }
    }
}
