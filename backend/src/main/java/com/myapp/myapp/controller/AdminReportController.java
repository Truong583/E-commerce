package com.myapp.myapp.controller;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import com.myapp.myapp.dto.report.OrderStatusReportItem;
import com.myapp.myapp.dto.report.RevenueReportResponse;
import com.myapp.myapp.dto.report.TopProductReportItem;
import com.myapp.myapp.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminReportController {

    private static final MediaType TEXT_CSV_UTF8 = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final ReportService reportService;

    @GetMapping("/revenue")
    public ResponseEntity<RevenueReportResponse> getRevenueReport(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(reportService.getRevenueReport(from, to));
    }

    @GetMapping("/top-products")
    public ResponseEntity<List<TopProductReportItem>> getTopProducts(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(reportService.getTopProducts(from, to, limit));
    }

    @GetMapping("/order-status-summary")
    public ResponseEntity<List<OrderStatusReportItem>> getOrderStatusSummary(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(reportService.getOrderStatusSummary(from, to));
    }

    @GetMapping("/revenue/export")
    public ResponseEntity<byte[]> exportRevenueReport(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        String csv = reportService.exportRevenueReportCsv(from, to);
        return buildCsvResponse("revenue-report.csv", csv);
    }

    @GetMapping("/top-products/export")
    public ResponseEntity<byte[]> exportTopProducts(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "50") int limit) {
        String csv = reportService.exportTopProductsCsv(from, to, limit);
        return buildCsvResponse("top-products-report.csv", csv);
    }

    private ResponseEntity<byte[]> buildCsvResponse(String fileName, String csvContent) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(TEXT_CSV_UTF8);
        headers.setContentDisposition(ContentDisposition.attachment().filename(fileName).build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok()
                .headers(headers)
                .body(csvContent.getBytes(StandardCharsets.UTF_8));
    }
}

