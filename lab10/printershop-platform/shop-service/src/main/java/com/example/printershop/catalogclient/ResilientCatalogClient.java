package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.exception.CatalogCircuitOpenException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class ResilientCatalogClient implements CatalogClient {
    private static final String INSTANCE = "catalog";

    private final CatalogClient delegate;

    public ResilientCatalogClient(@Qualifier("catalogClient") CatalogClient delegate) {
        this.delegate = delegate;
    }

    @Override
    @Retry(name = INSTANCE)
    @CircuitBreaker(name = INSTANCE, fallbackMethod = "priceRejected")
    public PriceInfo findPrice(Integer productId) {
        return delegate.findPrice(productId);
    }

    @Override
    @Retry(name = INSTANCE)
    @CircuitBreaker(name = INSTANCE, fallbackMethod = "stockRejected")
    public StockInfo findStock(Integer productId) {
        return delegate.findStock(productId);
    }

    @Override
    @Retry(name = INSTANCE)
    @CircuitBreaker(name = INSTANCE, fallbackMethod = "discountRejected")
    public DiscountInfo findDiscount(String username) {
        return delegate.findDiscount(username);
    }

    public PriceInfo priceRejected(Integer productId, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException("price of product " + productId, ex);
    }

    public StockInfo stockRejected(Integer productId, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException("stock of product " + productId, ex);
    }

    public DiscountInfo discountRejected(String username, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException("discount of customer " + username, ex);
    }
}
