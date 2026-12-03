package com.example.printershop.report;

import com.example.printershop.catalogclient.DiscountLookup;
import com.example.printershop.catalogclient.PriceLookup;
import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.exception.CatalogNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderDocuments {
    private static final String DEFAULT_CURRENCY = "UAH";

    private final PriceLookup priceLookup;
    private final DiscountLookup discountLookup;
    private final ReportFormats formats;
    private final Clock clock;

    public InvoiceView invoice(OrderResponse order) {
        List<InvoiceLineView> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        String currency = DEFAULT_CURRENCY;
        int position = 0;
        for (OrderItemResponse item : order.items()) {
            PriceInfo price = priceLookup.findPrice(item.productId());
            BigDecimal lineTotal = price.amount().multiply(BigDecimal.valueOf(item.quantity()));
            subtotal = subtotal.add(lineTotal);
            currency = price.currency();
            position++;
            lines.add(new InvoiceLineView(String.valueOf(position), item.productName(),
                    String.valueOf(item.quantity()), formats.money(price.amount()), formats.money(lineTotal)));
        }
        int discountPercent = discountPercent(order.customerUsername());
        BigDecimal total = subtotal.multiply(BigDecimal.valueOf(100L - discountPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal discountAmount = subtotal.setScale(2, RoundingMode.HALF_UP).subtract(total);
        return new InvoiceView(
                String.valueOf(order.id()),
                formats.dateTime(order.createdAt()),
                formats.dateTime(OffsetDateTime.now(clock)),
                formats.zoneId(),
                order.customerUsername(),
                currency,
                lines,
                formats.money(subtotal),
                String.valueOf(discountPercent),
                signed(discountAmount),
                formats.money(total));
    }

    private String signed(BigDecimal discountAmount) {
        String formatted = formats.money(discountAmount);
        return discountAmount.signum() > 0 ? "-" + formatted : formatted;
    }

    private int discountPercent(String username) {
        try {
            return discountLookup.findDiscount(username).percent();
        } catch (CatalogNotFoundException e) {
            return 0;
        }
    }
}
