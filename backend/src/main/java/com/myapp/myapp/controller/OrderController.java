package com.myapp.myapp.controller;

import java.util.List;

import com.myapp.myapp.dto.CreateOrderRequest;
import com.myapp.myapp.dto.OrderResponse;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateOrderRequest request) {
        OrderResponse response = orderService.placeOrder(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping({ "", "/me" })
    public ResponseEntity<List<OrderResponse>> getUserOrders(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ResponseEntity.ok(orderService.getUserOrders(currentUser.getId()));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrderById(currentUser, orderId));
    }

    @PutMapping("/{orderId}/pay")
    public ResponseEntity<OrderResponse> payOrder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.payOrder(currentUser, orderId));
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.cancelOrder(currentUser, orderId));
    }
}