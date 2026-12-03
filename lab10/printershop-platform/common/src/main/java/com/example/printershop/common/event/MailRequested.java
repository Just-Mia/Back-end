package com.example.printershop.common.event;

public record MailRequested(String eventId, String to, String subject, String body) {
}
