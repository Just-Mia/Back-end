package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.controller.ProductCatalogController;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import com.example.printershop.exception.GlobalExceptionHandler;
import com.example.printershop.exception.ProductNotFoundException;
import com.example.printershop.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProductCatalogControllerTest {

    @Mock
    private ProductService productService;

    @Mock
    private PriceLookup priceLookup;

    @Mock
    private StockLookup stockLookup;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductCatalogController(productService, priceLookup, stockLookup))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/products/{id}/price повертає ціну")
    void price_returnsPrice() throws Exception {
        when(priceLookup.findPrice(1)).thenReturn(new PriceInfo(1, new BigDecimal("100.50"), "UAH"));

        mockMvc.perform(get("/api/products/1/price"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(100.5))
                .andExpect(jsonPath("$.currency").value("UAH"));
    }

    @Test
    @DisplayName("GET /api/products/{id}/stock повертає залишок")
    void stock_returnsAvailable() throws Exception {
        when(stockLookup.findStock(1)).thenReturn(new StockInfo(1, 15));

        mockMvc.perform(get("/api/products/1/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(15));
    }

    @Test
    @DisplayName("неіснуючий товар 404 без звернення до каталогу")
    void price_unknownProduct_returns404() throws Exception {
        when(productService.getById(404)).thenThrow(new ProductNotFoundException(404));

        mockMvc.perform(get("/api/products/404/price")).andExpect(status().isNotFound());

        verifyNoInteractions(priceLookup);
    }

    @Test
    @DisplayName("ціни немає в каталозі 404")
    void price_notInCatalog_returns404() throws Exception {
        when(priceLookup.findPrice(2)).thenThrow(new CatalogNotFoundException("price of product 2"));

        mockMvc.perform(get("/api/products/2/price")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("каталог недоступний 503")
    void stock_catalogUnavailable_returns503() throws Exception {
        when(stockLookup.findStock(1)).thenThrow(new CatalogUnavailableException("down", null));

        mockMvc.perform(get("/api/products/1/stock")).andExpect(status().isServiceUnavailable());
    }
}
