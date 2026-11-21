package com.example.printershop.quartz;

import com.example.printershop.domain.model.Order;
import com.example.printershop.domain.model.OrderItem;
import com.example.printershop.domain.model.Product;
import com.example.printershop.integration.MailGateway;
import com.example.printershop.repository.DailyOrderReportRepository;
import com.example.printershop.repository.OrderRepository;
import com.example.printershop.repository.ProductRepository;
import com.example.printershop.service.DailyOrderReportService;
import com.example.printershop.service.OrderFollowUpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.liquibase.enabled=false"
})
class ScheduledJobsIdempotencyIT {

    private static final Instant NOW = Instant.parse("2026-10-21T12:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private DailyOrderReportRepository reportRepository;

    private final List<String> sentTo = new ArrayList<>();
    private boolean failMail;
    private Product product;

    private final MailGateway gateway = (to, subject, body) -> {
        if (failMail) {
            throw new IllegalStateException("smtp down");
        }
        sentTo.add(to);
    };

    @BeforeEach
    void setUp() {
        Product p = new Product();
        p.setName("Business cards");
        p.setDescription("500 pcs");
        product = productRepository.save(p);
    }

    private Order saveOrder(String user, OffsetDateTime createdAt, int quantity) {
        Order order = new Order();
        order.setCustomerUsername(user);
        order.setCreatedAt(createdAt);
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(quantity);
        order.setItems(new ArrayList<>(List.of(item)));
        return orderRepository.saveAndFlush(order);
    }

    private OffsetDateTime hoursAgo(int hours) {
        return OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC).minusHours(hours);
    }

    @Test
    @DisplayName("лист-подяка: другий запуск поспіль нічого не надсилає")
    void followUpSecondRunSendsNothing() {
        saveOrder("old@x.com", hoursAgo(5), 1);
        saveOrder("fresh@x.com", hoursAgo(0), 1);
        OrderFollowUpService service = new OrderFollowUpService(orderRepository, gateway, clock);

        int first = service.sendFollowUps(10, 60, 3);
        int second = service.sendFollowUps(10, 60, 3);

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(sentTo).containsExactly("old@x.com");
    }

    @Test
    @DisplayName("збій листа: кількість спроб обмежена, нескінченного циклу немає")
    void failedMailIsRetriedOnlyUpToTheLimit() {
        Order order = saveOrder("old@x.com", hoursAgo(5), 1);
        OrderFollowUpService service = new OrderFollowUpService(orderRepository, gateway, clock);
        failMail = true;

        for (int run = 0; run < 5; run++) {
            service.sendFollowUps(10, 60, 3);
        }

        Order reloaded = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(reloaded.getFollowUpAttempts()).isEqualTo(3);
        assertThat(reloaded.getFollowUpSentAt()).isNull();

        failMail = false;
        assertThat(service.sendFollowUps(10, 60, 3)).isZero();
        assertThat(sentTo).isEmpty();
    }

    @Test
    @DisplayName("добовий звіт: другий запуск не створює нового рядка й не змінює існуючий")
    void reportSecondRunChangesNothing() {

        saveOrder("a@x.com", OffsetDateTime.parse("2026-10-20T08:00:00Z"), 2);
        saveOrder("b@x.com", OffsetDateTime.parse("2026-10-20T10:00:00Z"), 3);
        saveOrder("c@x.com", OffsetDateTime.parse("2026-10-21T08:00:00Z"), 100);
        DailyOrderReportService service = new DailyOrderReportService(orderRepository, reportRepository, clock);

        DailyOrderReportService.ReportResult first = service.generate(1, "Europe/Kyiv");
        OffsetDateTime generatedAt = reportRepository.findAll().get(0).getGeneratedAt();
        DailyOrderReportService.ReportResult second = service.generate(1, "Europe/Kyiv");

        assertThat(first.changed()).isTrue();
        assertThat(first.ordersCount()).isEqualTo(2);
        assertThat(first.itemsCount()).isEqualTo(5);
        assertThat(second.changed()).isFalse();
        assertThat(reportRepository.findAll()).hasSize(1);
        assertThat(reportRepository.findAll().get(0).getGeneratedAt()).isEqualTo(generatedAt);
        assertThat(reportRepository.findAll().get(0).getOrdersCount()).isEqualTo(2);
    }
}
