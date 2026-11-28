package com.example.printershop.invoice;

import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/invoices")


public class InvoiceController {
    private final long delayMs;

    public InvoiceController(@Value("${invoice.simulated-delay-ms:1000}") long delayMs) {
        this.delayMs = delayMs;
    }


    @PostMapping(produces = MediaType.APPLICATION_PDF_VALUE)
    public byte[] render(@RequestBody OrderResponse order) {
        sleep(delayMs);
        List<String> lines = new ArrayList<>();
        lines.add("Invoice for order #" + order.id());
        lines.add("Customer: " + order.customerUsername());
        for (OrderItemResponse item : order.items()) {
            lines.add(item.productName() + " x " + item.quantity());
        }
        return PdfBuilder.buildPdf(lines);
    }


    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while rendering", e);
        }
    }
}
