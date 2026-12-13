package com.myapp.myapp.dto.report;

import java.math.BigDecimal;

import com.myapp.myapp.model.OrderStatus;

public record OrderStatusReportItem(
        OrderStatus status,
        long orderCount,
        BigDecimal totalAmount) {

    public OrderStatusReportItem(OrderStatus status, Long orderCount, BigDecimal totalAmount) {
        this(
                status,
                orderCount != null ? orderCount : 0L,
                totalAmount != null ? totalAmount : BigDecimal.ZERO);
    }
}

