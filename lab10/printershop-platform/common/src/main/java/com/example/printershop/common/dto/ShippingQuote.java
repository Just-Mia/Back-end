package com.example.printershop.common.dto;

import java.math.BigDecimal;

public record ShippingQuote(String carrier, int estimatedDays, BigDecimal price) {
}
