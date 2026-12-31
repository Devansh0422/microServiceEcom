package com.microservices.apigateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration
public class GatewayConfig {

    @Value("${EUREKA_SERVER_URL:http://localhost:8761}")
    private String eurekaServerUrl;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder, Environment env) {
        boolean isDocker = env.acceptsProfiles(Profiles.of("docker"));
        String userUri = isDocker ? "lb://user" : "http://localhost:8081";
        String orderUri = isDocker ? "lb://order" : "http://localhost:8083";
        String productUri = isDocker ? "lb://product" : "http://localhost:8082";

        return builder.routes()
                .route("user-service", r -> r.path("/users/**")
                        .filters(f -> f.rewritePath("^/users(?<segment>/?.*)", "/api/users${segment}")
                                .circuitBreaker(config -> config.setName("ecomBreaker")))
                        .uri(userUri))
                .route("order-service", r -> r.path("/orders/**", "/cart/**")
                        .filters(f -> f.rewritePath("^(?<segment>/.*)", "/api${segment}")
                        .circuitBreaker(config -> config.setName("ecomBreaker")))
                        .uri(orderUri))
                .route("product-service", r -> r.path("/products/**")
                        .filters(f -> f.rewritePath("^/products(?<segment>/?.*)", "/api/products${segment}")
                                .circuitBreaker(config -> config.setName("ecomBreaker").setFallbackUri("forward:/fallback/products")))
                        .uri(productUri))
                .route("eureka-server", r -> r.path("/eureka/main")
                        .filters(f -> f.setPath("/"))
                        .uri(eurekaServerUrl))
                .route("eureka-server-static", r -> r.path("/eureka/**")
                        .uri(eurekaServerUrl))
                .build();
    }
}
