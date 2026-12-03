package com.example.printershop.controller;

import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.domain.annotation.CurrentUser;
import com.example.printershop.domain.dto.OrderTotal;
import com.example.printershop.service.OrderPricingService;
import com.example.printershop.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor

public class OrderTotalController {
    private final OrderService orderService;
    private final OrderPricingService pricingService;

    @GetMapping("/{id}/total")
    public OrderTotal total(@PathVariable Integer id, @CurrentUser String username, Authentication auth) {
        boolean isAdmin = auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
        OrderResponse order = orderService.getOrder(id, username, isAdmin);
        return pricingService.calculate(order);
    }
}
