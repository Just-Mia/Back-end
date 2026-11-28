package com.example.printershop.invoice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;



@SpringBootTest(properties = "invoice.simulated-delay-ms=0")
class InvoiceServiceTest {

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
        assertThat(environment.getProperty("server.port")).isEqualTo("8083");
        assertThat(environment.getProperty("spring.application.name")).isEqualTo("invoice-service");
    }

    @Test

    void rendersAPdfForAnOrder() throws Exception {
        MvcResult result = mockMvc.perform(post("/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":5,"customerUsername":"customer","createdAt":"2026-10-27T10:00:00Z",
                                 "items":[{"productId":1,"productName":"Printer","quantity":2}]}"""))
                .andExpect(status().isOk())
                .andReturn();


        byte[] pdf = result.getResponse().getContentAsByteArray();
        String text = new String(pdf, StandardCharsets.US_ASCII);
        assertThat(text).startsWith("%PDF-1.4");
        assertThat(text).contains("Invoice for order #5").contains("Printer x 2");
    }
}
