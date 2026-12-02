package com.example.printershop.domain.dto;

import java.math.BigDecimal;

public record OrderTotal(Integer orderId, BigDecimal subtotal, int discountPercent, BigDecimal total, String currency) {
}
