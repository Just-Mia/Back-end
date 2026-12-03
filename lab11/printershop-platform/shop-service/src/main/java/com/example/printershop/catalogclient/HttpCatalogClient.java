package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

public class HttpCatalogClient implements CatalogClient {
    private final CatalogHttpClient api;

    public HttpCatalogClient(CatalogHttpClient api) {
        this.api = api;
    }

    @Override
    public PriceInfo findPrice(Integer productId) {
        return call(() -> api.price(productId), "price of product " + productId);
    }

    @Override
    public StockInfo findStock(Integer productId) {
        return call(() -> api.stock(productId), "stock of product " + productId);
    }

    @Override
    public DiscountInfo findDiscount(String username) {
        return call(() -> api.discount(username), "discount of customer " + username);
    }

    private <T> T call(Supplier<T> request, String what) {
        T result;
        try {
            result = request.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new CatalogNotFoundException(what);
        } catch (RestClientException e) {
            throw new CatalogUnavailableException("catalog-service (HTTP): " + e.getMessage(), e);
        }
        if (result == null) {
            throw new CatalogUnavailableException("catalog-service (HTTP) returned an empty body for " + what, null);
        }
        return result;
    }
}
