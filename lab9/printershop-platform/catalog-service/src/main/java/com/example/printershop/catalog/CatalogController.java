package com.example.printershop.catalog;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogController {
    private final CatalogStore store;

    public CatalogController(CatalogStore store) {
        this.store = store;
    }

    @GetMapping("/prices/{productId}")
    public ResponseEntity<PriceInfo> price(@PathVariable("productId") Integer productId) {
        return store.findPrice(productId).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/stock/{productId}")
    public ResponseEntity<StockInfo> stock(@PathVariable("productId") Integer productId) {
        return store.findStock(productId).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/discounts/{username}")
    public ResponseEntity<DiscountInfo> discount(@PathVariable("username") String username) {
        return store.findDiscount(username).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
