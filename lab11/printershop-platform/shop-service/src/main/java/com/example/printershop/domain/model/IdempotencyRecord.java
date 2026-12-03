package com.example.printershop.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Getter
@Setter
@Table(name = "idempotency_records")
@NoArgsConstructor


public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(name = "idempotency_key", nullable = false)
    private String idempotencyKey;

    private Integer statusCode;

    private String contentType;

    @Column(columnDefinition = "TEXT")
    private String responseBody;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    public IdempotencyRecord(String username, String idempotencyKey, OffsetDateTime createdAt) {
        this.username = username;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = createdAt;
    }
}
