package com.myapp.myapp.dto.report;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RevenueReportResponse(
        Instant from,
        Instant to,
        long totalOrders,
        long paidOrders,
        BigDecimal grossRevenue,
        BigDecimal paidRevenue,
        BigDecimal averageOrderValue,
        List<DailyRevenueItem> dailyBreakdown) {
}

