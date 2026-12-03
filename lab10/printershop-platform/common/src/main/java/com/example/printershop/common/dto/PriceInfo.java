package com.example.printershop.common.dto;

import java.math.BigDecimal;

public record PriceInfo(Integer productId, BigDecimal amount, String currency) {
}
