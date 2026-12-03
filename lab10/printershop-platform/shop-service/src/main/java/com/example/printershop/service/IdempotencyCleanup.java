package com.example.printershop.service;

import com.example.printershop.configuration.IdempotencyProperties;
import com.example.printershop.repository.IdempotencyRecordRepository;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.OffsetDateTime;

@Slf4j
@Component
public class IdempotencyCleanup {
    private final IdempotencyRecordRepository repository;
    private final IdempotencyProperties properties;
    private final Clock clock;
    private final int port;

    public IdempotencyCleanup(IdempotencyRecordRepository repository,
                              IdempotencyProperties properties,
                              Clock clock,
                              @Value("${server.port}") int port) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.port = port;
    }

    @Scheduled(cron = "${shop.scheduling.cleanup-cron}")
    @SchedulerLock(name = "idempotencyCleanup",
            lockAtMostFor = "${shop.scheduling.lock-at-most-for}",
            lockAtLeastFor = "${shop.scheduling.lock-at-least-for}")
    public void purgeExpired() {
        int removed = repository.deleteOlderThan(OffsetDateTime.now(clock).minus(properties.ttl()));
        log.info("[Scheduled] idempotency cleanup executed on instance with port {}, removed {} records", port, removed);
    }
}
