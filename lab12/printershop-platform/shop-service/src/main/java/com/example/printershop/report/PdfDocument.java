package com.example.printershop.report;

public record PdfDocument(byte[] content, String sha256, boolean stored) {
}
