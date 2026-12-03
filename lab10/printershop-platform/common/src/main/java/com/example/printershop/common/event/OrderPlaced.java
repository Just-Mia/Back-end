package com.example.printershop.common.event;

public record OrderPlaced(String eventId, Integer orderId, String customer, int itemCount) {
}
