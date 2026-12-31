package com.microservices.apigateway;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {

      // TEMPORARY: allow Eureka dashboard/static assets and health checks without a Bearer token
      String path = exchange.getRequest().getPath().value();
      if (path.startsWith("/eureka/") || path.equals("/actuator/health") || path.startsWith("/actuator/health/")) {
          return chain.filter(exchange);
      }

      String authHeader =  exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

      if(authHeader == null || !authHeader.startsWith("Bearer ")) {

          exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
          return exchange.getResponse().setComplete();
      }

        return chain.filter(exchange);
    }
}
