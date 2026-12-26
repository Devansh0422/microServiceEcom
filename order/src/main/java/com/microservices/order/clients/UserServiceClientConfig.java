package com.microservices.order.clients;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class UserServiceClientConfig {



    // Load-balanced RestClient: communication using service names

    @Bean
    public UserServiceClient userServiceClient(
            @Qualifier("loadBalancedRestClientBuilder")
            RestClient.Builder builder) {

        RestClient restClient = builder.clone()
                .baseUrl("http://user")
                .defaultStatusHandler(
                        HttpStatusCode::isError,
                        (req, response) -> RestClientErrorHandler.handleError("User service", req, response))
                .build();

        RestClientAdapter adapter =
                RestClientAdapter.create(restClient);

        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory.builderFor(adapter).build();

        return factory.createClient(UserServiceClient.class);
    }

}
