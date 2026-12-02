package com.example.printershop.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CatalogController(new CatalogStore(0))).build();
    }

    @Test
    @DisplayName("GET /prices/{id} повертає ціну")
    void price_returnsPrice() throws Exception {
        mockMvc.perform(get("/prices/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.amount").value(32000.0))
                .andExpect(jsonPath("$.currency").value("UAH"));
    }

    @Test
    @DisplayName("GET /prices/{id} невідомий товар 404")
    void price_unknownProduct_returns404() throws Exception {
        mockMvc.perform(get("/prices/999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /stock/{id} повертає залишок")
    void stock_returnsAvailable() throws Exception {
        mockMvc.perform(get("/stock/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(15));
    }

    @Test
    @DisplayName("GET /stock/{id} невідомий товар 404")
    void stock_unknownProduct_returns404() throws Exception {
        mockMvc.perform(get("/stock/999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /discounts/{username} повертає знижку")
    void discount_returnsPercent() throws Exception {
        mockMvc.perform(get("/discounts/customer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percent").value(10));
    }

    @Test
    @DisplayName("GET /discounts/{username} невідомий клієнт 404")
    void discount_unknownCustomer_returns404() throws Exception {
        mockMvc.perform(get("/discounts/ghost")).andExpect(status().isNotFound());
    }
}
