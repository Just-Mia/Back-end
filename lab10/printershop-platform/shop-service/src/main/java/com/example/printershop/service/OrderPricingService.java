package com.example.printershop.service;

import com.example.printershop.catalogclient.DiscountLookup;
import com.example.printershop.catalogclient.PriceLookup;
import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.domain.dto.OrderTotal;
import com.example.printershop.exception.CatalogNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class OrderPricingService {
    private static final String DEFAULT_CURRENCY = "UAH";

    private final PriceLookup priceLookup;
    private final DiscountLookup discountLookup;

    public OrderTotal calculate(OrderResponse order) {
        BigDecimal subtotal = BigDecimal.ZERO;
        String currency = DEFAULT_CURRENCY;
        for (OrderItemResponse item : order.items()) {
            PriceInfo price = priceLookup.findPrice(item.productId());
            subtotal = subtotal.add(price.amount().multiply(BigDecimal.valueOf(item.quantity())));
            currency = price.currency();
        }
        int discountPercent = discountPercent(order.customerUsername());
        BigDecimal total = subtotal.multiply(BigDecimal.valueOf(100L - discountPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new OrderTotal(order.id(), subtotal, discountPercent, total, currency);
    }

    private int discountPercent(String username) {
        try {
            return discountLookup.findDiscount(username).percent();
        } catch (CatalogNotFoundException e) {
            return 0;
        }
    }
}
