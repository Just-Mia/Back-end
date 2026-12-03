package com.example.printershop.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedDate;

import java.time.OffsetDateTime;

@MappedSuperclass
@Audited
@Getter
@Setter


public abstract class AuditableEntity extends AuditBase {

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;
}
