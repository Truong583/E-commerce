package com.myapp.myapp.dto;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class CartItemResponse {
    private Long itemId;
    private Long productId;
    private String productName;
    private String productSlug;
    private String imageUrl;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
}
