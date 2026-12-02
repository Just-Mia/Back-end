package com.example.printershop.catalogclient;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogClientConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(CatalogClientConfig.class)
            .withPropertyValues(
                    "shop.pricing.rest-url=http://localhost:8085",
                    "shop.pricing.grpc-target=localhost:9085",
                    "shop.pricing.connect-timeout-ms=1000",
                    "shop.pricing.read-timeout-ms=2000",
                    "shop.pricing.grpc-deadline-ms=2000");

    @Test
    @DisplayName("без властивості client обирається HTTP-адаптер")
    void defaultsToHttp() {
        runner.run(context -> assertThat(context.getBean(CatalogClient.class)).isInstanceOf(HttpCatalogClient.class));
    }

    @Test
    @DisplayName("client=http обирає HTTP-адаптер")
    void httpValue_selectsHttpAdapter() {
        runner.withPropertyValues("shop.pricing.client=http")
                .run(context -> assertThat(context.getBean(CatalogClient.class)).isInstanceOf(HttpCatalogClient.class));
    }

    @Test
    @DisplayName("client=grpc обирає gRPC-адаптер")
    void grpcValue_selectsGrpcAdapter() {
        runner.withPropertyValues("shop.pricing.client=grpc")
                .run(context -> assertThat(context.getBean(CatalogClient.class)).isInstanceOf(GrpcCatalogClient.class));
    }

    @Test
    @DisplayName("усі порти вказують на один і той самий адаптер")
    void portsShareTheSelectedAdapter() {
        runner.run(context -> {
            CatalogClient client = context.getBean(CatalogClient.class);
            assertThat(context.getBean(PriceLookup.class)).isSameAs(client);
            assertThat(context.getBean(StockLookup.class)).isSameAs(client);
            assertThat(context.getBean(DiscountLookup.class)).isSameAs(client);
        });
    }

    @Test
    @DisplayName("невідоме значення client зупиняє запуск")
    void unknownValue_failsStartup() {
        runner.withPropertyValues("shop.pricing.client=carrier-pigeon")
                .run(context -> assertThat(context).hasFailed());
    }
}
