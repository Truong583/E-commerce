package com.myapp.myapp.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.myapp.myapp.model.OrderStatus;

public record OrderResponse(
        Long id,
        OrderStatus status,
        String paymentMethod,
        BigDecimal itemsPrice,
        BigDecimal shippingPrice,
        BigDecimal taxPrice,
        BigDecimal totalPrice,
        @JsonProperty("isPaid")
        boolean isPaid,
        Instant paidAt,
        @JsonProperty("isDelivered")
        boolean isDelivered,
        Instant deliveredAt,
        Instant createdAt,
        List<OrderItemResponse> items,
        String customerName,
        String customerEmail,
        AddressResponse shippingAddress
) {
}
