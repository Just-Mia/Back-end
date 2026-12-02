package com.example.printershop.catalogclient;

import com.example.printershop.exception.ApplicationErrorResponse;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import com.example.printershop.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("CatalogNotFoundException 404")
    void notFound_returns404() {
        ResponseEntity<ApplicationErrorResponse> response = handler.handle(new CatalogNotFoundException("price of product 7"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getMessage()).contains("price of product 7");
    }

    @Test
    @DisplayName("CatalogUnavailableException 503")
    void unavailable_returns503() {
        ResponseEntity<ApplicationErrorResponse> response = handler.handle(new CatalogUnavailableException("down", null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
