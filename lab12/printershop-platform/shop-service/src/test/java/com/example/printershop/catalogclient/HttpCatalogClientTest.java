package com.example.printershop.catalogclient;

import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpCatalogClientTest {

    private HttpServer server;
    private HttpCatalogClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/prices/1", ex -> reply(ex, 200, "{\"productId\":1,\"amount\":100.50,\"currency\":\"UAH\"}"));
        server.createContext("/prices/404", ex -> reply(ex, 404, ""));
        server.createContext("/prices/400", ex -> reply(ex, 400, ""));
        server.createContext("/prices/500", ex -> reply(ex, 500, ""));
        server.createContext("/prices/9", ex -> {
            pause(1000);
            reply(ex, 200, "{\"productId\":9,\"amount\":1,\"currency\":\"UAH\"}");
        });
        server.createContext("/stock/1", ex -> reply(ex, 200, "{\"productId\":1,\"available\":15}"));
        server.createContext("/discounts/customer", ex -> reply(ex, 200, "{\"username\":\"customer\",\"percent\":10}"));
        server.createContext("/discounts/ghost", ex -> reply(ex, 404, ""));
        server.start();
        client = new HttpCatalogClient(CatalogClientConfig.httpApi(properties(server.getAddress().getPort())));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("200 відповідь перетворюється на PriceInfo")
    void findPrice_returnsPrice() {
        PriceInfo price = client.findPrice(1);

        assertThat(price.productId()).isEqualTo(1);
        assertThat(price.amount()).isEqualByComparingTo("100.50");
        assertThat(price.currency()).isEqualTo("UAH");
    }

    @Test
    @DisplayName("200 відповідь перетворюється на StockInfo")
    void findStock_returnsStock() {
        StockInfo stock = client.findStock(1);

        assertThat(stock.available()).isEqualTo(15);
    }

    @Test
    @DisplayName("200 відповідь перетворюється на DiscountInfo")
    void findDiscount_returnsDiscount() {
        DiscountInfo discount = client.findDiscount("customer");

        assertThat(discount.percent()).isEqualTo(10);
    }

    @Test
    @DisplayName("404 перетворюється на CatalogNotFoundException")
    void notFound_isMappedToCatalogNotFound() {
        assertThatThrownBy(() -> client.findPrice(404)).isInstanceOf(CatalogNotFoundException.class);
        assertThatThrownBy(() -> client.findDiscount("ghost")).isInstanceOf(CatalogNotFoundException.class);
    }

    @Test
    @DisplayName("5xx перетворюється на CatalogUnavailableException")
    void serverError_isMappedToUnavailable() {
        assertThatThrownBy(() -> client.findPrice(500)).isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    @DisplayName("інший 4xx статус перетворюється на CatalogUnavailableException")
    void otherClientError_isMappedToUnavailable() {
        assertThatThrownBy(() -> client.findPrice(400)).isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    @DisplayName("перевищення тайм-ауту читання перетворюється на CatalogUnavailableException")
    void readTimeout_isMappedToUnavailable() {
        assertThatThrownBy(() -> client.findPrice(9)).isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    @DisplayName("відмова у з'єднанні перетворюється на CatalogUnavailableException")
    void connectionRefused_isMappedToUnavailable() {
        server.stop(0);

        assertThatThrownBy(() -> client.findPrice(1)).isInstanceOf(CatalogUnavailableException.class);
    }

    private static CatalogProperties properties(int port) {
        return new CatalogProperties(CatalogProperties.Client.HTTP, "http://localhost:" + port,
                "localhost:9085", 300, 300, 300);
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
        exchange.close();
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
