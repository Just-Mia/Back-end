package com.example.printershop.catalogclient;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(CatalogProperties.class)


public class CatalogClientConfig {

    @Bean
    CatalogClient catalogClient(CatalogProperties properties) {
        return switch (properties.client()) {
            case HTTP -> new HttpCatalogClient(httpApi(properties));
            case GRPC -> new GrpcCatalogClient(grpcChannel(properties), properties.grpcDeadlineMs());
        };
    }

    static CatalogHttpClient httpApi(CatalogProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.connectTimeoutMs()))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
        RestClient restClient = RestClient.builder()
                .baseUrl(properties.restUrl())
                .requestFactory(requestFactory)
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(CatalogHttpClient.class);
    }

    static ManagedChannel grpcChannel(CatalogProperties properties) {
        return ManagedChannelBuilder.forTarget(properties.grpcTarget()).usePlaintext().build();
    }
}
