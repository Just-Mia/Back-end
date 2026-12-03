package com.example.printershop.notification;

import com.example.printershop.common.event.MailRequested;
import com.example.printershop.common.event.OrderPlaced;
import com.example.printershop.common.event.Topics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component

public class NotificationListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);


    private final NotificationStore store;
    private final JsonMapper jsonMapper;

    public NotificationListener(NotificationStore store, JsonMapper jsonMapper) {
        this.store = store;
        this.jsonMapper = jsonMapper;
    }


    @KafkaListener(topics = Topics.ORDER_PLACED)
    public void onOrderPlaced(String payload) {
        OrderPlaced event = jsonMapper.readValue(payload, OrderPlaced.class);
        log.info("Kafka received {}", event);
        register(event.eventId(), event.customer(), "Order #" + event.orderId() + " confirmed");
    }

    @KafkaListener(topics = Topics.MAIL_REQUESTS)
    public void onMailRequested(String payload) {
        MailRequested event = jsonMapper.readValue(payload, MailRequested.class);
        log.info("Kafka received mail request {} for {}", event.eventId(), event.to());
        register(event.eventId(), event.to(), event.subject());
    }

    private void register(String eventId, String to, String subject) {
        if (store.addOnce(eventId, to, subject)) {
            log.info("Mail '{}' sent to {}", subject, to);
        } else {
            log.info("Mail duplicate event {} ignored", eventId);
        }
    }
}
