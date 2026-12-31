package com.microservices.order.service;

import com.microservices.order.clients.ProductServiceClient;
import com.microservices.order.clients.UserServiceClient;
import com.microservices.order.dto.ProductResponse;
import com.microservices.order.dto.UserResponse;
import com.microservices.order.exception.ResourceNotFoundException;
import com.microservices.order.model.CartItem;
// import com.microservices.order.model.Product;  // Product belongs to product-service microservice
// import com.microservices.order.model.User;      // User belongs to user-service microservice
import com.microservices.order.dto.CartItemRequest;
import com.microservices.order.repository.CartItemRepository;
// import com.microservices.order.repository.ProductRepository;  // Not available in this microservice
// import com.microservices.order.repository.UserRepository;     // Not available in this microservice
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    // Hardcoded values for user/product details (replace with actual microservice calls when integrated)
    private final UserServiceClient userServiceClient; // Client to call user-service
    private static final BigDecimal HARDCODED_PRODUCT_PRICE = new BigDecimal("99.99");
    private static final int HARDCODED_STOCK_QUANTITY = 100;

    // private final ProductRepository productRepository;  // Product microservice repository — not in this service
    // private final UserRepository userRepository;        // User microservice repository — not in this service
    private final CartItemRepository cartItemRepository;
    private final ProductServiceClient productServiceClient; // Client to call product-service

    @CircuitBreaker(name = "productService" , fallbackMethod = "addToCartFallBack")
    public boolean addToCart(String userId, CartItemRequest request) {


        ProductResponse product = productServiceClient.getProductById(request.getProductid());
        if (product == null) {
            throw new ResourceNotFoundException("Product not found with id: " + request.getProductid());
        }
//         if (product == null) { return false; }
        String productId = String.valueOf(request.getProductid());
//
//        // TODO: Replace with actual product-service REST call for stock check
//         if (product.getStockQuantity() < request.getQuantity()) { return false; }
////        if (HARDCODED_STOCK_QUANTITY < request.getQuantity()) {
////            return false;
//        }

        // TODO: Replace with actual user-service REST call
        // Optional<User> userOpt = userRepository.findById(Long.valueOf(userId));
        // if (userOpt.isEmpty()) { return false; }

       UserResponse userResponse = userServiceClient.getUserDetails(userId);
       if (userResponse == null) {
              throw new ResourceNotFoundException("User not found with id: " + userId);
       }

        // TODO: Replace with actual product-service REST call for price
        // BigDecimal productPrice = product.getPrice();
        BigDecimal productPrice = HARDCODED_PRODUCT_PRICE;

        CartItem existingCartItem = cartItemRepository.findByUserIdAndProductId(userId, productId);
        if (existingCartItem != null) {
            existingCartItem.setQuantity(existingCartItem.getQuantity() + request.getQuantity());
            existingCartItem.setPrice(productPrice.multiply(BigDecimal.valueOf(existingCartItem.getQuantity())));
            cartItemRepository.save(existingCartItem);
        } else {
            CartItem cartItem = new CartItem();
            cartItem.setUserId(userId);
            cartItem.setProductId(productId);
            cartItem.setQuantity(request.getQuantity());
            cartItem.setPrice(productPrice.multiply(BigDecimal.valueOf(request.getQuantity())));
            cartItemRepository.save(cartItem);
        }
        return true;
    }

    public boolean deleteItemFromCart(String userId, Long productId) {

        // TODO: Replace with actual product-service and user-service REST calls
        // Optional<Product> productOpt = productRepository.findById(productId);
        // Optional<User> userOpt = userRepository.findById(Long.valueOf(userId));
        // if (productOpt.isPresent() && userOpt.isPresent()) { ... }

        String productIdStr = String.valueOf(productId);
        cartItemRepository.deleteByUserIdAndProductId(userId, productIdStr);
        return true;
    }

    public boolean addToCartFallBack(String userId, CartItemRequest request, Exception t) {
        // Log the error or handle it as needed
       t.printStackTrace();
       return false; // Indicate failure to add to cart
    }

    public List<CartItem> getCart(String userId) {
        // TODO: Replace with actual user-service REST call to validate user
        // return userRepository.findById(Long.valueOf(userId)).map(cartItemRepository::findByUser).orElseGet(List::of);
        return cartItemRepository.findByUserId(userId);
    }

    public void clearCart(String userId) {
        // TODO: Replace with actual user-service REST call to validate user
        // userRepository.findById(Long.valueOf(userId)).ifPresent(cartItemRepository::deleteByUser);
        cartItemRepository.deleteByUserId(userId);
    }
}

