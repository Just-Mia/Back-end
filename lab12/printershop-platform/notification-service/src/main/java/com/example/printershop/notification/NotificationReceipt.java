package com.example.printershop.notification;

public record NotificationReceipt(String eventId, String to, String subject, String status) {
}
