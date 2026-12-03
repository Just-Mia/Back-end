package com.example.printershop.repository;

import com.example.printershop.domain.model.StoredDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StoredDocumentRepository extends JpaRepository<StoredDocument, Long> {

    Optional<StoredDocument> findByDocumentTypeAndOrderId(String documentType, Integer orderId);
}
