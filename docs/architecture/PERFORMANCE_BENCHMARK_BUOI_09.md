# Performance Benchmark Report — Buổi 09 (5,500+ Rows & N+1 Optimization)

Ngày đo: 2026-12-13  
Môi trường DB: PostgreSQL 16 (`my-postgres` container)  
Tập dữ liệu benchmark (`prostore_bench`): **5.510** `products`, **2.500** `orders`, **3.000** `audit_logs`.  
Phương pháp: Warm-up 3 lần, lấy **trung vị (median) của 50 lần gọi liên tiếp** bằng `clock_timestamp()` + phân tích kế hoạch thực thi `EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)` trước và sau khi áp dụng [V4__buoi9_performance_indexes.sql](file:///d:/Du_An_Thuong_Mai_Dien_Tu/database/migrations/V4__buoi9_performance_indexes.sql).

## 1. So sánh Median (50 lần chạy) & Query Plan (Trước vs Sau V4 Index)

| Truy vấn | Plan Trước V4 | Median Trước | Plan Sau V4 | Median Sau | Cải thiện |
| :--- | :--- | :---: | :--- | :---: | :---: |
| **Q1:** `products` lọc `active`, sort `price ASC, id ASC`, `OFFSET 4000` | `Seq Scan` + `Sort (602kB)` | `2.9200 ms` | `Index Scan (idx_products_active_price_id)` | `0.6730 ms` | **4.3× nhanh hơn** (bỏ Sort RAM) |
| **Q2:** `products` theo `category_id=1`, sort `created_at DESC, id DESC` | `Incremental Sort` + Filter (69 rows bỏ) | `0.0780 ms` | `Index Scan (idx_products_active_cat_created_id)` | `0.0640 ms` | Bỏ `Incremental Sort` & 0 row bị lọc thừa |
| **Q3:** `products` theo `product_type='AFFILIATE'`, sort `created_at DESC, id DESC` | `Incremental Sort` + Filter (35 rows bỏ) | `0.0780 ms` | `Index Scan (idx_products_active_type_created_id)` | `0.0670 ms` | Bỏ `Incremental Sort` & 0 row bị lọc thừa |
| **Q4:** `orders` tổng hợp doanh thu 14 ngày (`GROUP BY` ngày) | `Seq Scan on orders` (`shared hit=36`) | `0.4870 ms` | `Bitmap Index Scan (idx_orders_created_status_total)` (`shared hit=9`) | `0.2330 ms` | **2.1× nhanh hơn**, giảm 4× page reads |
| **Q5:** `audit_logs` lọc `action='LOGIN_FAILED'`, `entity_type='AUTH'` | `Incremental Sort` + Filter (86 rows bỏ) | `0.0560 ms` | `Index Only Scan (idx_audit_logs_action_entity_created_id)` | `0.0560 ms` | Chuyển sang `Index Only Scan` (0 sort) |

## 2. Tối ưu N+1, Cache & Thực thi Song song ở Tầng Ứng dụng
1. **Diệt N+1 trên Danh mục (`CategoryService` + `CategoryRepository`):** Thay thế vòng lặp gọi `countByCategoryIdAndActiveTrue` bằng 1 truy vấn JPQL duy nhất `findAllWithActiveProductCount()` (`LEFT JOIN ... GROUP BY`).
2. **Cache danh mục (`CacheConfig`):** Bật `@EnableCaching` với `@Cacheable("categories")` trên `CategoryService.getAllCategories()` và tự động `@CacheEvict("categories")` khi Admin tạo/sửa/xóa sản phẩm.
3. **N+1 trên Product/Order/Cart:** Gắn `@EntityGraph(attributePaths = {"category"})` trên `ProductRepository.findAll(Specification, Pageable)`, `@EntityGraph(attributePaths = {"items"})` trên `OrderRepository.findByUserIdOrderByCreatedAtDesc`, và `@BatchSize(size = 50)` trên `Order.items` & `Cart.items`.
4. **Song song hóa Frontend (`frontend/lib/actions/order.actions.ts`):** Chuyển 6 truy vấn Prisma độc lập trong `getOrderSummary()` sang chạy đồng thời qua `Promise.all([...])`.

