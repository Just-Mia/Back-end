package com.example.printershop.catalog;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

@Component
public class CatalogStore {
    private static final String CURRENCY = "UAH";

    private final Map<Integer, BigDecimal> prices = Map.of(
            1, new BigDecimal("32000.00"),
            2, new BigDecimal("21000.00"));
    private final Map<Integer, Integer> stock = Map.of(1, 15, 2, 8);
    private final Map<String, Integer> discounts = Map.of("customer", 10, "admin", 20);
    private final long delayMs;

    public CatalogStore(@Value("${catalog.simulated-delay-ms:0}") long delayMs) {
        this.delayMs = delayMs;
    }

    public Optional<PriceInfo> findPrice(Integer productId) {
        pause();
        return Optional.ofNullable(prices.get(productId))
                .map(amount -> new PriceInfo(productId, amount, CURRENCY));
    }

    public Optional<StockInfo> findStock(Integer productId) {
        pause();
        return Optional.ofNullable(stock.get(productId))
                .map(available -> new StockInfo(productId, available));
    }

    public Optional<DiscountInfo> findDiscount(String username) {
        pause();
        return Optional.ofNullable(discounts.get(username))
                .map(percent -> new DiscountInfo(username, percent));
    }

    private void pause() {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading catalog data", e);
        }
    }
}
