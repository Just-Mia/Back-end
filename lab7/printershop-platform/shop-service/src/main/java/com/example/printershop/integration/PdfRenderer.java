package com.example.printershop.integration;

import com.example.printershop.common.dto.OrderResponse;

public interface PdfRenderer {

    byte[] render(OrderResponse order);
}
