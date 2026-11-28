package com.example.printershop.shipping;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;



@SpringBootTest(properties = "shipping.simulated-delay-ms=0")
class ShippingServiceTest {
    private static final String ORDER_WITH_THREE_PIECES = """
            {"id":7,"customerUsername":"customer","createdAt":"2026-10-27T10:00:00Z",
             "items":[{"productId":1,"productName":"Printer","quantity":2},
                      {"productId":2,"productName":"Toner","quantity":1}]}""";



    @Autowired
    private WebApplicationContext context;

    @Autowired
    private Environment environment;

    private MockMvc mockMvc;



    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }




    @Test
    void ownApplicationYmlDefinesOwnPortAndName() {
        assertThat(environment.getProperty("server.port")).isEqualTo("8084");
        assertThat(environment.getProperty("spring.application.name")).isEqualTo("shipping-service");
    }

    @Test
    void quotePriceGrowsWithTotalQuantity() throws Exception {
        mockMvc.perform(post("/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ORDER_WITH_THREE_PIECES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.carrier").value("Nova Poshta"))
                .andExpect(jsonPath("$.estimatedDays").value(2))
                .andExpect(jsonPath("$.price").value(80));



    }
}
