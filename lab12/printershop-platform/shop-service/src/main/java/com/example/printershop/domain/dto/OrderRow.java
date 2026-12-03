package com.example.printershop.domain.dto;

import java.time.OffsetDateTime;

public record OrderRow(Integer id, String customerUsername, OffsetDateTime createdAt, Long positions, Long units) {
}
