package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.OrderItemResponse;
import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.domain.dto.OrderTotal;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import com.example.printershop.service.OrderPricingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderPricingServiceTest {

    @Mock
    private PriceLookup priceLookup;

    @Mock
    private DiscountLookup discountLookup;

    private OrderPricingService service;

    private final OrderResponse order = new OrderResponse(5, "customer", OffsetDateTime.now(),
            List.of(new OrderItemResponse(1, "Laptop", 2), new OrderItemResponse(2, "Smartphone", 1)));

    @BeforeEach
    void setUp() {
        service = new OrderPricingService(priceLookup, discountLookup);
        when(priceLookup.findPrice(1)).thenReturn(new PriceInfo(1, new BigDecimal("100.00"), "UAH"));
        when(priceLookup.findPrice(2)).thenReturn(new PriceInfo(2, new BigDecimal("50.00"), "UAH"));
    }

    @Test
    @DisplayName("сума рахується за цінами каталогу з урахуванням знижки")
    void calculate_appliesDiscount() {
        when(discountLookup.findDiscount("customer")).thenReturn(new DiscountInfo("customer", 10));

        OrderTotal total = service.calculate(order);

        assertThat(total.subtotal()).isEqualByComparingTo("250.00");
        assertThat(total.discountPercent()).isEqualTo(10);
        assertThat(total.total()).isEqualByComparingTo("225.00");
        assertThat(total.currency()).isEqualTo("UAH");
    }

    @Test
    @DisplayName("відсутня знижка дорівнює нулю")
    void calculate_missingDiscount_meansNoDiscount() {
        when(discountLookup.findDiscount("customer")).thenThrow(new CatalogNotFoundException("discount"));

        OrderTotal total = service.calculate(order);

        assertThat(total.discountPercent()).isZero();
        assertThat(total.total()).isEqualByComparingTo("250.00");
    }

    @Test
    @DisplayName("недоступність каталогу не приховується")
    void calculate_catalogUnavailable_propagates() {
        when(discountLookup.findDiscount("customer")).thenThrow(new CatalogUnavailableException("down", null));

        assertThatThrownBy(() -> service.calculate(order)).isInstanceOf(CatalogUnavailableException.class);
    }
}
