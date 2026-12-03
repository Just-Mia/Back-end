package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

public interface CatalogHttpClient {

    @GetExchange("/prices/{productId}")
    PriceInfo price(@PathVariable("productId") Integer productId);

    @GetExchange("/stock/{productId}")
    StockInfo stock(@PathVariable("productId") Integer productId);

    @GetExchange("/discounts/{username}")
    DiscountInfo discount(@PathVariable("username") String username);
}
