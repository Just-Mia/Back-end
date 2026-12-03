package com.example.printershop.catalog;

import com.example.printershop.catalog.grpc.CatalogDataGrpc;
import com.example.printershop.catalog.grpc.CustomerRef;
import com.example.printershop.catalog.grpc.ProductRef;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class CatalogGrpcServiceTest {

    private Server server;
    private ManagedChannel channel;
    private CatalogDataGrpc.CatalogDataBlockingStub stub;

    @BeforeEach
    void setUp() throws IOException {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name)
                .directExecutor()
                .addService(new CatalogGrpcService(new CatalogStore(0)))
                .build()
                .start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
        stub = CatalogDataGrpc.newBlockingStub(channel);
    }

    @AfterEach
    void tearDown() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    @DisplayName("GetPrice повертає ціну")
    void getPrice_returnsPrice() {
        var reply = stub.getPrice(ProductRef.newBuilder().setProductId(2).build());

        assertThat(reply.getProductId()).isEqualTo(2);
        assertThat(reply.getAmount()).isEqualTo("21000.00");
        assertThat(reply.getCurrency()).isEqualTo("UAH");
    }

    @Test
    @DisplayName("GetPrice невідомий товар NOT_FOUND")
    void getPrice_unknownProduct_returnsNotFound() {
        assertThat(codeOf(() -> stub.getPrice(ProductRef.newBuilder().setProductId(999).build()))).isEqualTo(Status.Code.NOT_FOUND);
    }

    @Test
    @DisplayName("GetStock повертає залишок")
    void getStock_returnsAvailable() {
        var reply = stub.getStock(ProductRef.newBuilder().setProductId(1).build());

        assertThat(reply.getAvailable()).isEqualTo(15);
    }

    @Test
    @DisplayName("GetStock невідомий товар NOT_FOUND")
    void getStock_unknownProduct_returnsNotFound() {
        assertThat(codeOf(() -> stub.getStock(ProductRef.newBuilder().setProductId(999).build()))).isEqualTo(Status.Code.NOT_FOUND);
    }

    @Test
    @DisplayName("GetDiscount повертає знижку")
    void getDiscount_returnsPercent() {
        var reply = stub.getDiscount(CustomerRef.newBuilder().setUsername("admin").build());

        assertThat(reply.getPercent()).isEqualTo(20);
    }

    @Test
    @DisplayName("GetDiscount невідомий клієнт NOT_FOUND")
    void getDiscount_unknownCustomer_returnsNotFound() {
        assertThat(codeOf(() -> stub.getDiscount(CustomerRef.newBuilder().setUsername("ghost").build()))).isEqualTo(Status.Code.NOT_FOUND);
    }

    private static Status.Code codeOf(ThrowingCallable call) {
        return ((StatusRuntimeException) catchThrowable(call)).getStatus().getCode();
    }
}
