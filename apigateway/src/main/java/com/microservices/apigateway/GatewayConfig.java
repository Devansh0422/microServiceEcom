package com.microservices.apigateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Value("${EUREKA_SERVER_URL:http://localhost:8761}")
    private String eurekaServerUrl;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r.path("/api/users/**")
                        .uri("lb://user"))
                .route("order-service", r -> r.path("/api/orders/**", "/api/cart/**")
                        .uri("lb://order"))
                .route("product-service", r -> r.path("/api/products/**")
                        .uri("lb://product"))
                .route("eureka-server", r -> r.path("/eureka/main")
                        .filters(f -> f.setPath("/"))
                        .uri(eurekaServerUrl))
                .route("eureka-server-static", r -> r.path("/eureka/**")
                        .uri(eurekaServerUrl))
                .build();
    }
}
