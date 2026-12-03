package com.example.printershop.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("shop.idempotency")
public record IdempotencyProperties(Duration ttl) {
}
