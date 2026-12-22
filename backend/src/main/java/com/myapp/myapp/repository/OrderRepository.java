package com.myapp.myapp.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.myapp.myapp.dto.report.OrderStatusReportItem;
import com.myapp.myapp.model.Order;
import com.myapp.myapp.model.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    @EntityGraph(attributePaths = {"items", "user", "shippingAddress"})
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Override
    @EntityGraph(attributePaths = {"items", "user", "shippingAddress"})
    Page<Order> findAll(Specification<Order> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"items", "user", "shippingAddress"})
    Optional<Order> findWithDetailsById(Long id);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            SELECT TO_CHAR(o.created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD') AS reportDate,
                   COUNT(o.id) AS orderCount,
                   COALESCE(SUM(CASE WHEN o.is_paid = TRUE THEN 1 ELSE 0 END), 0) AS paidOrderCount,
                   COALESCE(SUM(o.total_price), 0) AS grossRevenue,
                   COALESCE(SUM(CASE WHEN o.is_paid = TRUE THEN o.total_price ELSE 0 END), 0) AS paidRevenue
            FROM orders o
            WHERE o.status <> 'CANCELLED'
              AND o.created_at >= :from
              AND o.created_at <= :to
            GROUP BY TO_CHAR(o.created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD')
            ORDER BY reportDate ASC
            """, nativeQuery = true)
    List<DailyRevenueProjection> findDailyRevenue(
            @Param("from") Instant from,
            @Param("to") Instant to);

    @Query("""
            SELECT new com.myapp.myapp.dto.report.OrderStatusReportItem(
                o.status,
                COUNT(o.id),
                SUM(o.totalPrice)
            )
            FROM Order o
            WHERE o.createdAt >= :from
              AND o.createdAt <= :to
            GROUP BY o.status
            ORDER BY o.status ASC
            """)
    List<OrderStatusReportItem> findOrderStatusSummary(
            @Param("from") Instant from,
            @Param("to") Instant to);

    interface DailyRevenueProjection {
        String getReportDate();

        long getOrderCount();

        long getPaidOrderCount();

        BigDecimal getGrossRevenue();

        BigDecimal getPaidRevenue();
    }
}
