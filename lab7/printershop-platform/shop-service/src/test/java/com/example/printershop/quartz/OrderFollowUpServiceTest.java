package com.example.printershop.quartz;

import com.example.printershop.domain.model.Order;
import com.example.printershop.integration.MailGateway;
import com.example.printershop.repository.OrderRepository;
import com.example.printershop.service.OrderFollowUpService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderFollowUpServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-21T12:00:00Z");

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private MailGateway mailGateway;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private OrderFollowUpService service() {
        return new OrderFollowUpService(orderRepository, mailGateway, clock);
    }

    private static Order order(int id, String user) {
        Order o = new Order();
        o.setId(id);
        o.setCustomerUsername(user);
        return o;
    }

    @Test
    @DisplayName("надсилає лист і позначає замовлення; cutoff = now - minAge, розмір порції = batchSize")

    void sendsAndMarksOrders() {
        Order a = order(1, "a@x.com");
        Order b = order(2, "b@x.com");
        when(orderRepository.findPendingFollowUps(eq(3), any(), any())).thenReturn(List.of(a, b));

        int sent = service().sendFollowUps(10, 60, 3);

        assertThat(sent).isEqualTo(2);
        assertThat(a.getFollowUpSentAt()).isEqualTo(OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC));
        assertThat(b.getFollowUpSentAt()).isNotNull();
        verify(mailGateway).send(eq("a@x.com"), anyString(), anyString());
        verify(mailGateway).send(eq("b@x.com"), anyString(), anyString());
        verify(orderRepository).saveAll(List.of(a, b));

        ArgumentCaptor<OffsetDateTime> cutoff = ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findPendingFollowUps(eq(3), cutoff.capture(), page.capture());
        assertThat(cutoff.getValue()).isEqualTo(OffsetDateTime.ofInstant(NOW.minusSeconds(3600), ZoneOffset.UTC));
        assertThat(page.getValue().getPageSize()).isEqualTo(10);
    }

    @Test
    @DisplayName("немає що надсилати - нічого не відбувається")

    void nothingPendingDoesNothing() {
        when(orderRepository.findPendingFollowUps(eq(3), any(), any())).thenReturn(List.of());

        assertThat(service().sendFollowUps(10, 60, 3)).isZero();

        verifyNoInteractions(mailGateway);
        verify(orderRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("збій одного листа не зупиняє решту: замовлення лишається без позначки, лічильник спроб зростає")

    void oneFailureDoesNotStopTheBatch() {
        Order bad = order(1, "bad@x.com");
        Order good = order(2, "good@x.com");
        when(orderRepository.findPendingFollowUps(eq(3), any(), any())).thenReturn(List.of(bad, good));
        doThrow(new IllegalStateException("smtp down")).when(mailGateway).send(eq("bad@x.com"), anyString(), anyString());

        int sent = service().sendFollowUps(10, 60, 3);

        assertThat(sent).isEqualTo(1);
        assertThat(bad.getFollowUpSentAt()).isNull();
        assertThat(bad.getFollowUpAttempts()).isEqualTo(1);
        assertThat(good.getFollowUpSentAt()).isNotNull();
        assertThat(good.getFollowUpAttempts()).isZero();
        verify(orderRepository).saveAll(List.of(bad, good));
    }


    @Test
    @DisplayName("некоректні параметри - явна помилка, БД не чіпаємо")
    void invalidArgumentsAreRejected() {
        assertThatThrownBy(() -> service().sendFollowUps(0, 60, 3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service().sendFollowUps(5, -1, 3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service().sendFollowUps(5, 60, 0)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(orderRepository, mailGateway);
    }
}
