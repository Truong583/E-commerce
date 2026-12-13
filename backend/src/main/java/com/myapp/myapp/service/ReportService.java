package com.myapp.myapp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.myapp.myapp.dto.report.DailyRevenueItem;
import com.myapp.myapp.dto.report.OrderStatusReportItem;
import com.myapp.myapp.dto.report.RevenueReportResponse;
import com.myapp.myapp.dto.report.TopProductReportItem;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.repository.OrderItemRepository;
import com.myapp.myapp.repository.OrderRepository;
import com.myapp.myapp.util.CsvExportUtil;
import com.myapp.myapp.util.PaginationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Transactional(readOnly = true)
    public RevenueReportResponse getRevenueReport(Instant from, Instant to) {
        TimeRange range = resolveRange(from, to);
        List<OrderRepository.DailyRevenueProjection> rows =
                orderRepository.findDailyRevenue(range.from(), range.to());

        List<DailyRevenueItem> dailyBreakdown = new ArrayList<>(rows.size());
        long totalOrders = 0L;
        long paidOrders = 0L;
        BigDecimal grossRevenue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal paidRevenue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (OrderRepository.DailyRevenueProjection row : rows) {
            BigDecimal dayGross = normalizeMoney(row.getGrossRevenue());
            BigDecimal dayPaid = normalizeMoney(row.getPaidRevenue());
            dailyBreakdown.add(new DailyRevenueItem(
                    row.getReportDate(),
                    row.getOrderCount(),
                    row.getPaidOrderCount(),
                    dayGross,
                    dayPaid));

            totalOrders += row.getOrderCount();
            paidOrders += row.getPaidOrderCount();
            grossRevenue = grossRevenue.add(dayGross);
            paidRevenue = paidRevenue.add(dayPaid);
        }

        BigDecimal averageOrderValue = totalOrders == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : grossRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);

        return new RevenueReportResponse(
                range.from(),
                range.to(),
                totalOrders,
                paidOrders,
                grossRevenue,
                paidRevenue,
                averageOrderValue,
                dailyBreakdown);
    }

    @Transactional(readOnly = true)
    public List<TopProductReportItem> getTopProducts(Instant from, Instant to, int limit) {
        TimeRange range = resolveRange(from, to);
        int safeLimit = PaginationUtils.clampSize(limit);
        return orderItemRepository.findTopProducts(range.from(), range.to(), PageRequest.of(0, safeLimit))
                .stream()
                .map(item -> new TopProductReportItem(
                        item.productId(),
                        item.productName(),
                        item.totalQuantitySold(),
                        normalizeMoney(item.totalRevenue()),
                        item.orderCount()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderStatusReportItem> getOrderStatusSummary(Instant from, Instant to) {
        TimeRange range = resolveRange(from, to);
        return orderRepository.findOrderStatusSummary(range.from(), range.to())
                .stream()
                .map(item -> new OrderStatusReportItem(
                        item.status(),
                        item.orderCount(),
                        normalizeMoney(item.totalAmount())))
                .toList();
    }

    @Transactional(readOnly = true)
    public String exportRevenueReportCsv(Instant from, Instant to) {
        RevenueReportResponse report = getRevenueReport(from, to);
        StringBuilder csv = new StringBuilder();
        csv.append("date,order_count,paid_order_count,gross_revenue,paid_revenue\n");
        for (DailyRevenueItem item : report.dailyBreakdown()) {
            csv.append(CsvExportUtil.joinRow(List.of(
                            CsvExportUtil.escapeText(item.date()),
                            CsvExportUtil.formatNumeric(item.orderCount()),
                            CsvExportUtil.formatNumeric(item.paidOrderCount()),
                            CsvExportUtil.formatNumeric(item.grossRevenue()),
                            CsvExportUtil.formatNumeric(item.paidRevenue()))))
                    .append('\n');
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String exportTopProductsCsv(Instant from, Instant to, int limit) {
        List<TopProductReportItem> items = getTopProducts(from, to, limit);
        StringBuilder csv = new StringBuilder();
        csv.append("product_id,product_name,total_quantity_sold,total_revenue,order_count\n");
        for (TopProductReportItem item : items) {
            csv.append(CsvExportUtil.joinRow(List.of(
                            CsvExportUtil.formatNumeric(item.productId()),
                            CsvExportUtil.escapeText(item.productName()),
                            CsvExportUtil.formatNumeric(item.totalQuantitySold()),
                            CsvExportUtil.formatNumeric(item.totalRevenue()),
                            CsvExportUtil.formatNumeric(item.orderCount()))))
                    .append('\n');
        }
        return csv.toString();
    }

    private TimeRange resolveRange(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Khoảng thời gian không hợp lệ: from phải nhỏ hơn hoặc bằng to");
        }
        Instant effectiveFrom = from != null ? from : Instant.EPOCH;
        Instant effectiveTo = to != null ? to : Instant.now().plusSeconds(86400);
        return new TimeRange(effectiveFrom, effectiveTo);
    }

    private BigDecimal normalizeMoney(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : value.setScale(2, RoundingMode.HALF_UP);
    }

    private record TimeRange(Instant from, Instant to) {
    }
}

