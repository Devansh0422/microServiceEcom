//
//package com.microservices.order.clients;
//
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.cloud.client.loadbalancer.LoadBalanced;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.context.annotation.Primary;
//import org.springframework.http.HttpStatusCode;
//import org.springframework.web.client.RestClient;
//import org.springframework.web.client.support.RestClientAdapter;
//import org.springframework.web.service.invoker.HttpServiceProxyFactory;
//
//@Configuration
//public class ProductServiceClientConfig {
//
//    // Normal builder: for direct HTTP calls, including Eureka's
//    // own HTTP transport when it resolves this builder.
//    @Bean
//    @Primary
//    public RestClient.Builder directRestClientBuilder() {
//        return RestClient.builder();
//    }
//
//    // Load-balanced builder: for calls using service names,
//    // such as http://product.
//    @Bean
//    @LoadBalanced
//    public RestClient.Builder loadBalancedRestClientBuilder() {
//        return RestClient.builder();
//    }
//
//
//    @Bean
//    public ProductServiceClient productServiceClient(
//            @Qualifier("loadBalancedRestClientBuilder")
//            RestClient.Builder builder) {
//
//        RestClient restClient = builder
//                .baseUrl("http://product")
//                .defaultStatusHandler(
//                        status -> status.value() == 404,
//                        (request, response) -> {
//                            throw new IllegalArgumentException(
//                                    "Product not found"
//                            );
//                        })
//                .defaultStatusHandler(
//                        HttpStatusCode::is4xxClientError,
//                        (request, response) -> {
//                            throw new IllegalArgumentException(
//                                    "Product service returned: "
//                                            + response.getStatusCode()
//                            );
//                        })
//                .build();
//
//        RestClientAdapter adapter = RestClientAdapter.create(restClient);
//
//        HttpServiceProxyFactory factory =
//                HttpServiceProxyFactory.builderFor(adapter).build();
//
//        return factory.createClient(ProductServiceClient.class);
//    }
//}
//
//package com.microservices.order.clients;
//
//import org.springframework.cloud.client.loadbalancer.LoadBalanced;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.context.annotation.Primary;
//import org.springframework.http.HttpStatusCode;
//import org.springframework.web.client.RestClient;
//import org.springframework.web.client.support.RestClientAdapter;
//import org.springframework.web.service.invoker.HttpServiceProxyFactory;
//
//@Configuration
//public class ProductServiceClientConfig {
//
//    // Normal RestClient: Eureka and direct HTTP communication
//    @Bean
//    @Primary
//    public RestClient.Builder directRestClientBuilder() {
//        return RestClient.builder();
//    }
//
//    @Bean
//    @LoadBalanced
//    public RestClient.Builder restClientBuilder() {
//        return RestClient.builder();
//    }
//
//    @Bean
//    public ProductServiceClient productServiceClient(
//            RestClient.Builder builder) {
//
//        RestClient restClient = builder
//                .baseUrl("http://product")
//                .defaultStatusHandler(
//                        HttpStatusCode::is4xxClientError,
//                        (request, response) -> {
//                            // Let the normal HTTP error handling apply.
//                        })
//                .build();
//
//        RestClientAdapter adapter =
//                RestClientAdapter.create(restClient);
//
//        HttpServiceProxyFactory factory =
//                HttpServiceProxyFactory.builderFor(adapter).build();
//
//        return factory.createClient(ProductServiceClient.class);
//    }
//}



package com.microservices.order.clients;

import com.microservices.order.dto.ProductResponse;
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
public class ProductServiceClientConfig {


    @Bean
    public ProductServiceClient productServiceClient(
            @Qualifier("loadBalancedRestClientBuilder")
            RestClient.Builder builder) {

        RestClient restClient = builder.clone()
                .baseUrl("http://product")
                .defaultStatusHandler(
                        HttpStatusCode::isError,
                        (req, response) -> RestClientErrorHandler.handleError("Product service", req, response))
                .build();

        RestClientAdapter adapter =
                RestClientAdapter.create(restClient);

        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory.builderFor(adapter).build();

        return factory.createClient(ProductServiceClient.class);
    }
}
