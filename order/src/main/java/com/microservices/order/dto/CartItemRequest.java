package com.microservices.order.dto;

import lombok.Data;

@Data
public class CartItemRequest {

    private String productid;
    private Integer quantity;
}
