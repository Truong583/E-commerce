package com.myapp.myapp.dto.report;

import java.math.BigDecimal;

public record TopProductReportItem(
        Long productId,
        String productName,
        long totalQuantitySold,
        BigDecimal totalRevenue,
        long orderCount) {

    public TopProductReportItem(
            Long productId,
            String productName,
            Long totalQuantitySold,
            BigDecimal totalRevenue,
            Long orderCount) {
        this(
                productId,
                productName,
                totalQuantitySold != null ? totalQuantitySold : 0L,
                totalRevenue != null ? totalRevenue : BigDecimal.ZERO,
                orderCount != null ? orderCount : 0L);
    }
}

