package com.example.printershop.integration;

import com.example.printershop.common.dto.OrderResponse;
import com.example.printershop.common.dto.ShippingQuote;


public interface ShippingApi {

    ShippingQuote quote(OrderResponse order);
}
