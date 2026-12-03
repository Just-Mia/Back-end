package com.example.printershop.controller;

import com.example.printershop.catalogclient.PriceLookup;
import com.example.printershop.catalogclient.StockLookup;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor

public class ProductCatalogController {
    private final ProductService productService;
    private final PriceLookup priceLookup;
    private final StockLookup stockLookup;

    @GetMapping("/{id}/price")
    public PriceInfo price(@PathVariable Integer id) {
        productService.getById(id);
        return priceLookup.findPrice(id);
    }

    @GetMapping("/{id}/stock")
    public StockInfo stock(@PathVariable Integer id) {
        productService.getById(id);
        return stockLookup.findStock(id);
    }
}
