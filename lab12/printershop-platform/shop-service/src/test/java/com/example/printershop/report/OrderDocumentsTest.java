package com.example.printershop.report;

import com.example.printershop.catalogclient.DiscountLookup;
import com.example.printershop.catalogclient.PriceLookup;
import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.exception.CatalogNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderDocumentsTest {

    private final PriceLookup priceLookup = mock(PriceLookup.class);
    private final DiscountLookup discountLookup = mock(DiscountLookup.class);
    private final ReportFormats formats = new ReportFormats(
            new ReportProperties("Europe/Kyiv", 10, 5, 2, "f.ttf", "b.ttf"));
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
    private final OrderDocuments documents = new OrderDocuments(priceLookup, discountLookup, formats, clock);

    private OrderResponse order() {
        return new OrderResponse(7, "customer", OffsetDateTime.parse("2026-11-28T21:30:00Z"), List.of(
                new OrderItemResponse(1, "Принтер", 2),
                new OrderItemResponse(2, "Папір", 3)));
    }

    @Test
    @DisplayName("Підсумки, знижка і дати обчислюються у Java")
    void computesTotalsDiscountAndDates() {
        when(priceLookup.findPrice(1)).thenReturn(new PriceInfo(1, new BigDecimal("1000.00"), "UAH"));
        when(priceLookup.findPrice(2)).thenReturn(new PriceInfo(2, new BigDecimal("100.00"), "UAH"));
        when(discountLookup.findDiscount("customer")).thenReturn(new DiscountInfo("customer", 10));

        InvoiceView view = documents.invoice(order());

        assertThat(view.getNumber()).isEqualTo("7");
        assertThat(view.getLines()).hasSize(2);
        assertThat(view.getSubtotal()).isEqualTo("2\u00A0300,00");
        assertThat(view.getDiscountPercent()).isEqualTo("10");
        assertThat(view.getDiscountAmount()).isEqualTo("-230,00");
        assertThat(view.getTotal()).isEqualTo("2\u00A0070,00");
        assertThat(view.getOrderDate()).isEqualTo("28.11.2026 23:30");
        assertThat(view.getIssuedAt()).isEqualTo("29.11.2026 12:00");
    }

    @Test
    @DisplayName("Без знижки сума не змінюється")
    void noDiscountWhenCatalogHasNone() {
        when(priceLookup.findPrice(1)).thenReturn(new PriceInfo(1, new BigDecimal("10.00"), "UAH"));
        when(priceLookup.findPrice(2)).thenReturn(new PriceInfo(2, new BigDecimal("5.00"), "UAH"));
        when(discountLookup.findDiscount("customer")).thenThrow(new CatalogNotFoundException("discount of customer"));

        InvoiceView view = documents.invoice(order());

        assertThat(view.getDiscountPercent()).isEqualTo("0");
        assertThat(view.getDiscountAmount()).isEqualTo("0,00");
        assertThat(view.getTotal()).isEqualTo("35,00");
    }
}
