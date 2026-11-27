package com.example.printershop.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;


@Entity
@Getter
@Setter

@Table(name = "daily_order_reports")

@NoArgsConstructor
@AllArgsConstructor

public class DailyOrderReport {

    @Id
    @Column(name = "report_date")
    private LocalDate reportDate;

    @Column(nullable = false)
    private long ordersCount;

    @Column(nullable = false)
    private long itemsCount;

    @Column(nullable = false)
    private OffsetDateTime generatedAt;
}
