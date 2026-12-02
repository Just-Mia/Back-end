package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.StockInfo;

public interface StockLookup {
    StockInfo findStock(Integer productId);
}
