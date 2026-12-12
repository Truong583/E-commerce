package com.myapp.myapp.controller;

import java.util.List;

import com.myapp.myapp.dto.OrderResponse;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        OrderResponse response = orderService.placeOrder(currentUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping({ "", "/me" })
    public ResponseEntity<List<OrderResponse>> getUserOrders(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        List<OrderResponse> orders = orderService.getUserOrders(currentUser.getId());
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long orderId) {
        OrderResponse response = orderService.getOrderById(currentUser, orderId);
        return ResponseEntity.ok(response);
    }
}

