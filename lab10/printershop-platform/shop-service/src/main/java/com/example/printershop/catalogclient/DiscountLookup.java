package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.DiscountInfo;

public interface DiscountLookup {
    DiscountInfo findDiscount(String username);
}
