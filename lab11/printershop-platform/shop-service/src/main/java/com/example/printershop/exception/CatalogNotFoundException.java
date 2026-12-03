package com.example.printershop.exception;

public class CatalogNotFoundException extends RuntimeException {
    public CatalogNotFoundException(String what) {
        super("Not found in catalog-service: " + what);
    }
}
