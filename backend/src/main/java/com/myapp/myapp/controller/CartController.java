package com.myapp.myapp.controller;

import com.myapp.myapp.dto.AddCartRequest;
import com.myapp.myapp.dto.CartResponse;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> getCart(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        CartResponse response = cartService.getCart(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<CartResponse> addToCart(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AddCartRequest request) {
        CartResponse response = cartService.addToCart(currentUser.getId(), request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<CartResponse> removeFromCart(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long productId) {
        CartResponse response = cartService.removeFromCart(currentUser.getId(), productId);
        return ResponseEntity.ok(response);
    }
}

