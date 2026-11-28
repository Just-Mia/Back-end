package com.example.printershop.notification;

import com.example.printershop.common.event.MailRequested;
import com.example.printershop.common.event.OrderPlaced;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;



class NotificationListenerTest {
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private NotificationStore store;
    private NotificationListener listener;



    @BeforeEach
    void setUp() {
        store = new NotificationStore();
        listener = new NotificationListener(store, jsonMapper);
    }

    private String json(Object event) {
        return jsonMapper.writeValueAsString(event);
    }


    @Test
    @DisplayName("OrderPlaced  з'являється один запис ")
    void orderPlacedCreatesOneReceipt() {
        listener.onOrderPlaced(json(new OrderPlaced("e-1", 7, "alice", 2)));

        assertThat(store.all()).hasSize(1);
        NotificationReceipt receipt = store.all().get(0);
        assertThat(receipt.eventId()).isEqualTo("e-1");
        assertThat(receipt.to()).isEqualTo("alice");
        assertThat(receipt.subject()).isEqualTo("Order #7 confirmed");
        assertThat(receipt.status()).isEqualTo("SENT");
    }


    @Test
    @DisplayName("та сама подія вдруге ")
    void sameEventTwiceIsProcessedOnce() {
        String payload = json(new OrderPlaced("e-1", 7, "alice", 2));

        listener.onOrderPlaced(payload);
        var afterFirst = store.all();
        listener.onOrderPlaced(payload);

        assertThat(store.all()).hasSize(1).isEqualTo(afterFirst);
    }



    @Test
    @DisplayName("різні події створюють різні записи")
    void differentEventsAreBothProcessed() {
        listener.onOrderPlaced(json(new OrderPlaced("e-1", 7, "alice", 2)));
        listener.onOrderPlaced(json(new OrderPlaced("e-2", 8, "alice", 1)));

        assertThat(store.all()).hasSize(2);
    }



    @Test
    @DisplayName("повторна доставка не дублює лист")
    void mailRequestedIsIdempotent() {
        String payload = json(new MailRequested("m-1", "bob", "How was your order?", "text"));

        listener.onMailRequested(payload);
        listener.onMailRequested(payload);

        assertThat(store.all()).hasSize(1);
        assertThat(store.all().get(0).to()).isEqualTo("bob");
        assertThat(store.all().get(0).subject()).isEqualTo("How was your order?");
    }



    @Test
    @DisplayName("пошкоджене повідомлення запис не створюється")
    void malformedPayloadIsRejected() {
        assertThatThrownBy(() -> listener.onOrderPlaced("not a json")).isInstanceOf(JacksonException.class);

        assertThat(store.all()).isEmpty();
    }
}
