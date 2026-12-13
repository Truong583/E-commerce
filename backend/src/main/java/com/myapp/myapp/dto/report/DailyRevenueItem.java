package com.myapp.myapp.dto.report;

import java.math.BigDecimal;

public record DailyRevenueItem(
        String date,
        long orderCount,
        long paidOrderCount,
        BigDecimal grossRevenue,
        BigDecimal paidRevenue) {
}

