package com.myapp.myapp.repository;

import java.time.Instant;
import java.util.List;

import com.myapp.myapp.dto.report.TopProductReportItem;
import com.myapp.myapp.model.OrderItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    boolean existsByProductId(Long productId);

    @Query("""
            SELECT new com.myapp.myapp.dto.report.TopProductReportItem(
                oi.product.id,
                oi.productName,
                SUM(oi.quantity),
                SUM(oi.subtotal),
                COUNT(DISTINCT o.id)
            )
            FROM OrderItem oi
            JOIN oi.order o
            WHERE o.status <> com.myapp.myapp.model.OrderStatus.CANCELLED
              AND o.createdAt >= :from
              AND o.createdAt <= :to
            GROUP BY oi.product.id, oi.productName
            ORDER BY SUM(oi.subtotal) DESC, oi.product.id ASC
            """)
    List<TopProductReportItem> findTopProducts(
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}

