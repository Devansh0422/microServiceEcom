package com.microservices.apigateway;


import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class fallBackController {

    @GetMapping("/fallback/products")
    public ResponseEntity<List<String>> productFallBack() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(List.of("Product Service is down, please try again later.")) ;
    }


}
