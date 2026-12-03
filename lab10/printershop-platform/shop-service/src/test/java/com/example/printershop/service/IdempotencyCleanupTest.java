package com.example.printershop.service;

import com.example.printershop.configuration.IdempotencyProperties;
import com.example.printershop.repository.IdempotencyRecordRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class IdempotencyCleanupTest {

    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    @Mock
    private IdempotencyRecordRepository repository;

    @Test
    @DisplayName("видаляє записи старші за ttl")
    void purgeExpired_deletesRecordsOlderThanTtl() {
        IdempotencyCleanup cleanup = new IdempotencyCleanup(repository,
                new IdempotencyProperties(Duration.ofHours(24)), Clock.fixed(NOW, ZoneOffset.UTC), 8080);

        cleanup.purgeExpired();

        verify(repository).deleteOlderThan(OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC).minusHours(24));
    }
}
