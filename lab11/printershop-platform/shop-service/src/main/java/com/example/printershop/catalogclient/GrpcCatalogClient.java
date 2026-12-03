package com.example.printershop.catalogclient;

import com.example.printershop.catalog.grpc.CatalogDataGrpc;
import com.example.printershop.catalog.grpc.CatalogDataGrpc.CatalogDataBlockingStub;
import com.example.printershop.catalog.grpc.CustomerRef;
import com.example.printershop.catalog.grpc.ProductRef;
import com.example.printershop.common.dto.DiscountInfo;
import com.example.printershop.common.dto.PriceInfo;
import com.example.printershop.common.dto.StockInfo;
import com.example.printershop.exception.CatalogNotFoundException;
import com.example.printershop.exception.CatalogUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public class GrpcCatalogClient implements CatalogClient, AutoCloseable {
    private final ManagedChannel channel;
    private final CatalogDataBlockingStub stub;
    private final long deadlineMs;

    public GrpcCatalogClient(ManagedChannel channel, long deadlineMs) {
        this.channel = channel;
        this.stub = CatalogDataGrpc.newBlockingStub(channel);
        this.deadlineMs = deadlineMs;
    }

    @Override
    public PriceInfo findPrice(Integer productId) {
        var reply = call(s -> s.getPrice(ProductRef.newBuilder().setProductId(productId).build()),
                "price of product " + productId);
        return new PriceInfo(reply.getProductId(), new BigDecimal(reply.getAmount()), reply.getCurrency());
    }

    @Override
    public StockInfo findStock(Integer productId) {
        var reply = call(s -> s.getStock(ProductRef.newBuilder().setProductId(productId).build()),
                "stock of product " + productId);
        return new StockInfo(reply.getProductId(), reply.getAvailable());
    }

    @Override
    public DiscountInfo findDiscount(String username) {
        var reply = call(s -> s.getDiscount(CustomerRef.newBuilder().setUsername(username).build()),
                "discount of customer " + username);
        return new DiscountInfo(reply.getUsername(), reply.getPercent());
    }

    @Override
    public void close() {
        channel.shutdown();
        try {
            if (!channel.awaitTermination(2, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            channel.shutdownNow();
        }
    }

    private <T> T call(Function<CatalogDataBlockingStub, T> request, String what) {
        try {
            return request.apply(stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS));
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new CatalogNotFoundException(what);
            }
            throw new CatalogUnavailableException("catalog-service (gRPC " + e.getStatus().getCode() + "): "
                    + e.getStatus().getDescription(), e);
        }
    }
}
