package com.example.printershop.exception;

public class CatalogCircuitOpenException extends RuntimeException {
    public CatalogCircuitOpenException(String what, Throwable cause) {
        super("Catalog service is temporarily unavailable: circuit breaker is open, call rejected (" + what + ")", cause);
    }
}
