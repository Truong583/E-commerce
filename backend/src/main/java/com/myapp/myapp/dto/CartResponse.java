package com.myapp.myapp.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

@Data
public class CartResponse {
    private Long cartId;
    private List<CartItemResponse> items;
    private BigDecimal itemsPrice;
    private BigDecimal shippingPrice;
    private BigDecimal taxPrice;
    private BigDecimal totalPrice;
}
