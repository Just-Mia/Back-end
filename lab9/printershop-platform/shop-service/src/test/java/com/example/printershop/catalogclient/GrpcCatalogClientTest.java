package com.example.printershop.catalogclient;

import com.example.printershop.catalog.grpc.CatalogDataGrpc;
import com.example.printershop.catalog.grpc.CustomerRef;
import com.example.printershop.catalog.grpc.DiscountReply;
import com.example.printershop.catalog.grpc.PriceReply;
import com.example.printershop.catalog.grpc.ProductRef;
import com.example.printershop.catalog.grpc.StockReply;
import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrpcCatalogClientTest {

    private Server server;
    private GrpcCatalogClient client;

    @BeforeEach
    void setUp() throws IOException {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).addService(new FakeCatalog()).build().start();
        client = new GrpcCatalogClient(InProcessChannelBuilder.forName(name).build(), 300);
    }

    @AfterEach
    void tearDown() {
        client.close();
        server.shutdownNow();
    }

    @Test
    @DisplayName("відповідь перетворюється на PriceInfo")
    void findPrice_returnsPrice() {
        PriceInfo price = client.findPrice(1);

        assertThat(price.productId()).isEqualTo(1);
        assertThat(price.amount()).isEqualByComparingTo("100.50");
        assertThat(price.currency()).isEqualTo("UAH");
    }

    @Test
    @DisplayName("відповідь перетворюється на StockInfo")
    void findStock_returnsStock() {
        StockInfo stock = client.findStock(1);

        assertThat(stock.available()).isEqualTo(15);
    }

    @Test
    @DisplayName("відповідь перетворюється на DiscountInfo")
    void findDiscount_returnsDiscount() {
        DiscountInfo discount = client.findDiscount("customer");

        assertThat(discount.percent()).isEqualTo(10);
    }

    @Test
    @DisplayName("NOT_FOUND перетворюється на CatalogNotFoundException")
    void notFound_isMappedToCatalogNotFound() {
        assertThatThrownBy(() -> client.findPrice(404)).isInstanceOf(CatalogNotFoundException.class);
        assertThatThrownBy(() -> client.findDiscount("ghost")).isInstanceOf(CatalogNotFoundException.class);
    }

    @Test
    @DisplayName("статус, відмінний від NOT_FOUND, перетворюється на CatalogUnavailableException")
    void otherStatus_isMappedToUnavailable() {
        assertThatThrownBy(() -> client.findPrice(500)).isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    @DisplayName("перевищення deadline перетворюється на CatalogUnavailableException")
    void deadlineExceeded_isMappedToUnavailable() {
        assertThatThrownBy(() -> client.findPrice(9))
                .isInstanceOf(CatalogUnavailableException.class)
                .hasMessageContaining("DEADLINE_EXCEEDED");
    }

    @Test
    @DisplayName("недоступний сервер перетворюється на CatalogUnavailableException")
    void serverDown_isMappedToUnavailable() throws InterruptedException {
        server.shutdownNow();
        server.awaitTermination(2, TimeUnit.SECONDS);

        assertThatThrownBy(() -> client.findPrice(1)).isInstanceOf(CatalogUnavailableException.class);
    }

    private static class FakeCatalog extends CatalogDataGrpc.CatalogDataImplBase {

        @Override
        public void getPrice(ProductRef request, StreamObserver<PriceReply> observer) {
            switch (request.getProductId()) {
                case 404 -> observer.onError(Status.NOT_FOUND.asRuntimeException());
                case 500 -> observer.onError(Status.INTERNAL.asRuntimeException());
                case 9 -> {
                }
                default -> {
                    observer.onNext(PriceReply.newBuilder()
                            .setProductId(request.getProductId())
                            .setAmount("100.50")
                            .setCurrency("UAH")
                            .build());
                    observer.onCompleted();
                }
            }
        }

        @Override
        public void getStock(ProductRef request, StreamObserver<StockReply> observer) {
            observer.onNext(StockReply.newBuilder().setProductId(request.getProductId()).setAvailable(15).build());
            observer.onCompleted();
        }

        @Override
        public void getDiscount(CustomerRef request, StreamObserver<DiscountReply> observer) {
            if (request.getUsername().equals("ghost")) {
                observer.onError(Status.NOT_FOUND.asRuntimeException());
                return;
            }
            observer.onNext(DiscountReply.newBuilder().setUsername(request.getUsername()).setPercent(10).build());
            observer.onCompleted();
        }
    }
}
