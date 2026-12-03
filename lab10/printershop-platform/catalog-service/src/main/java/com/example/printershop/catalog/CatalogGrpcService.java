package com.example.printershop.catalog;

import com.example.printershop.catalog.grpc.CatalogDataGrpc;
import com.example.printershop.catalog.grpc.CustomerRef;
import com.example.printershop.catalog.grpc.DiscountReply;
import com.example.printershop.catalog.grpc.PriceReply;
import com.example.printershop.catalog.grpc.ProductRef;
import com.example.printershop.catalog.grpc.StockReply;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import java.util.Optional;
import java.util.function.Function;

public class CatalogGrpcService extends CatalogDataGrpc.CatalogDataImplBase {
    private final CatalogStore store;

    public CatalogGrpcService(CatalogStore store) {
        this.store = store;
    }

    @Override
    public void getPrice(ProductRef request, StreamObserver<PriceReply> responseObserver) {
        respond(responseObserver, store.findPrice(request.getProductId()),
                price -> PriceReply.newBuilder()
                        .setProductId(price.productId())
                        .setAmount(price.amount().toPlainString())
                        .setCurrency(price.currency())
                        .build(),
                "No price for product " + request.getProductId());
    }

    @Override
    public void getStock(ProductRef request, StreamObserver<StockReply> responseObserver) {
        respond(responseObserver, store.findStock(request.getProductId()),
                stock -> StockReply.newBuilder()
                        .setProductId(stock.productId())
                        .setAvailable(stock.available())
                        .build(),
                "No stock for product " + request.getProductId());
    }

    @Override
    public void getDiscount(CustomerRef request, StreamObserver<DiscountReply> responseObserver) {
        respond(responseObserver, store.findDiscount(request.getUsername()),
                discount -> DiscountReply.newBuilder()
                        .setUsername(discount.username())
                        .setPercent(discount.percent())
                        .build(),
                "No discount for customer " + request.getUsername());
    }

    private static <T, R> void respond(StreamObserver<R> observer, Optional<T> found,
                                       Function<T, R> mapper, String notFoundMessage) {
        if (found.isEmpty()) {
            observer.onError(Status.NOT_FOUND.withDescription(notFoundMessage).asRuntimeException());
            return;
        }
        observer.onNext(mapper.apply(found.get()));
        observer.onCompleted();
    }
}
