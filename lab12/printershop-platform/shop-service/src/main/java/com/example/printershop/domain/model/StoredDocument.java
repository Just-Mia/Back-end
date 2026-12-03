package com.example.printershop.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Getter
@Setter
@Table(name = "stored_documents")
@NoArgsConstructor
public class StoredDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_type", nullable = false, length = 64)
    private String documentType;

    @Column(name = "order_id", nullable = false)
    private Integer orderId;

    @Column(nullable = false)
    private byte[] content;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public StoredDocument(String documentType, Integer orderId, byte[] content, String sha256, OffsetDateTime createdAt) {
        this.documentType = documentType;
        this.orderId = orderId;
        this.content = content;
        this.sha256 = sha256;
        this.createdAt = createdAt;
    }
}
