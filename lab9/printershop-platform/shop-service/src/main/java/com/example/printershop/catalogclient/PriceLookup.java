package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.PriceInfo;

public interface PriceLookup {
    PriceInfo findPrice(Integer productId);
}
