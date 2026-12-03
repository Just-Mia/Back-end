package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.configuration.CurrentUserArgumentResolver;
import com.example.printershop.controller.OrderTotalController;
import com.example.printershop.domain.dto.OrderTotal;
import com.example.printershop.exception.CatalogUnavailableException;
import com.example.printershop.exception.GlobalExceptionHandler;
import com.example.printershop.service.OrderPricingService;
import com.example.printershop.service.OrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrderTotalControllerTest {

    @Mock
    private OrderService orderService;

    @Mock
    private OrderPricingService pricingService;

    private MockMvc mockMvc;
    private TestingAuthenticationToken auth;
    private final OrderResponse order = new OrderResponse(3, "customer", OffsetDateTime.now(), List.of());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderTotalController(orderService, pricingService))
                .setCustomArgumentResolvers(new CurrentUserArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        auth = new TestingAuthenticationToken("customer", "n/a", "ROLE_USER");
        auth.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/orders/{id}/total повертає суму зі знижкою")
    void total_returnsTotal() throws Exception {
        when(orderService.getOrder(3, "customer", false)).thenReturn(order);
        when(pricingService.calculate(order)).thenReturn(
                new OrderTotal(3, new BigDecimal("250.00"), 10, new BigDecimal("225.00"), "UAH"));

        mockMvc.perform(get("/api/orders/3/total").principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(3))
                .andExpect(jsonPath("$.discountPercent").value(10))
                .andExpect(jsonPath("$.total").value(225.0));
    }

    @Test
    @DisplayName("каталог недоступний 503")
    void total_catalogUnavailable_returns503() throws Exception {
        when(orderService.getOrder(3, "customer", false)).thenReturn(order);
        when(pricingService.calculate(order)).thenThrow(new CatalogUnavailableException("down", null));

        mockMvc.perform(get("/api/orders/3/total").principal(auth))
                .andExpect(status().isServiceUnavailable());
    }
}
