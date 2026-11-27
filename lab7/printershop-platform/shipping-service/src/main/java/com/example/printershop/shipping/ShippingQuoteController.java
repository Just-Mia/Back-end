package com.example.printershop.shipping;

import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.ShippingQuote;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;


@RestController


@RequestMapping("/quotes")

public class ShippingQuoteController {

    private final long delayMs;


    public ShippingQuoteController(@Value("${shipping.simulated-delay-ms:1000}") long delayMs) {
        this.delayMs = delayMs;
    }




    @PostMapping
    public ShippingQuote quote(@RequestBody OrderResponse order) {
        sleep(delayMs);
        int totalQuantity = order.items().stream().mapToInt(OrderItemResponse::quantity).sum();
        return new ShippingQuote("Nova Poshta", 2, BigDecimal.valueOf(50L + 10L * totalQuantity));
    }


    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calculating a quote", e);
        }
    }
}
