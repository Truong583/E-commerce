package com.myapp.myapp.controller;

import com.myapp.myapp.dto.AddCartRequest;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping
    public ResponseEntity<CartResponse> addToCart(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody AddCartRequest request) {
        CartResponse response = cartService.addToCart(userId, request);
        return ResponseEntity.ok(response);
    }
}

