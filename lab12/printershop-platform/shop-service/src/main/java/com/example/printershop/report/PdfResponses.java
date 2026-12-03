package com.example.printershop.report;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class PdfResponses {

    private PdfResponses() {
    }

    static ResponseEntity<byte[]> ok(PdfDocument document, String fileName) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .header("X-Document-Source", document.stored() ? "stored" : "generated")
                .header("X-Document-Sha256", document.sha256())
                .contentLength(document.content().length)
                .body(document.content());
    }
}
