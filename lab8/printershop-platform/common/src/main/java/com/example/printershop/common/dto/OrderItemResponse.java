package com.example.printershop.common.dto;

public record OrderItemResponse(Integer productId, String productName, int quantity) {
}
