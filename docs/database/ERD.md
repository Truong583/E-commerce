# Thiết kế Cơ sở Dữ liệu (ERD & Data Dictionary) — Prostore

> Tài liệu mô tả 11 bảng PostgreSQL khớp 100% với [V1__init_schema.sql](file:///d:/Du_An_Thuong_Mai_Dien_Tu/database/migrations/V1__init_schema.sql) và [V2__seed_data.sql](file:///d:/Du_An_Thuong_Mai_Dien_Tu/database/seeds/V2__seed_data.sql).

---

## 1. Sơ đồ Thực thể Quan hệ (ERD)

```mermaid
erDiagram
    roles ||--o{ users : "assigns"
    users ||--o{ user_sessions : "owns"
    users ||--o{ audit_logs : "performs"
    users ||--o{ addresses : "saves"
    users ||--o| carts : "has_one"
    users ||--o{ orders : "places"
    categories ||--o{ products : "groups"
    products ||--o{ cart_items : "referenced_by"
    carts ||--o{ cart_items : "contains"
    addresses ||--o{ orders : "ships_to"
    orders ||--o{ order_items : "contains"
    products ||--o{ order_items : "snapshot_in"

    roles {
        bigint id PK
        varchar code UK
        varchar description
        timestamptz created_at
    }

    users {
        bigint id PK
        bigint role_id FK
        varchar email UK
        varchar password_hash
        varchar first_name
        varchar last_name
        varchar phone
        boolean is_active
        timestamptz created_at
        timestamptz updated_at
    }

    user_sessions {
        bigint id PK
        bigint user_id FK
        varchar refresh_token_hash UK
        varchar user_agent
        varchar ip_address
        timestamptz expires_at
        timestamptz revoked_at
        timestamptz created_at
    }

    audit_logs {
        bigint id PK
        bigint actor_user_id FK
        varchar action
        varchar entity_type
        varchar entity_id
        jsonb metadata
        timestamptz created_at
    }

    addresses {
        bigint id PK
        bigint user_id FK
        varchar full_name
        varchar street
        varchar city
        varchar postal_code
        varchar country
        boolean is_default
        timestamptz created_at
        timestamptz updated_at
    }

    categories {
        bigint id PK
        varchar name UK
        varchar slug UK
        text description
        timestamptz created_at
    }

    products {
        bigint id PK
        bigint category_id FK
        varchar product_type
        varchar name
        varchar slug UK
        varchar brand
        text description
        numeric price
        int stock_quantity
        text image_url
        jsonb images
        numeric rating
        int num_reviews
        boolean is_featured
        varchar merchant
        text affiliate_url
        varchar highlight_tag
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    carts {
        bigint id PK
        bigint user_id FK
        timestamptz created_at
        timestamptz updated_at
    }

    cart_items {
        bigint id PK
        bigint cart_id FK
        bigint product_id FK
        int quantity
        timestamptz created_at
        timestamptz updated_at
    }

    orders {
        bigint id PK
        bigint user_id FK
        bigint shipping_address_id FK
        varchar payment_method
        numeric items_price
        numeric shipping_price
        numeric tax_price
        numeric total_price
        boolean is_paid
        timestamptz paid_at
        boolean is_delivered
        timestamptz delivered_at
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    order_items {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name
        text image_url
        int quantity
        numeric unit_price
        numeric subtotal
    }
```

---

## 2. Quy tắc Kỹ thuật Bắt buộc
1. **Tên bảng số nhiều chữ thường:** `roles`, `users`, `user_sessions`, `audit_logs`, `addresses`, `categories`, `products`, `carts`, `cart_items`, `orders`, `order_items`.
2. **Tiền tệ dùng `NUMERIC(12,2)`:** Toàn bộ cột tài chính (`price`, `items_price`, `shipping_price`, `tax_price`, `total_price`, `unit_price`, `subtotal`) dùng `NUMERIC(12,2)` (tương đương `DECIMAL(12,2)`), tuyệt đối cấm `FLOAT`/`DOUBLE` để tránh sai số làm tròn nhị phân.
3. **Phân tách `DIRECT` vs `AFFILIATE` tại tầng DB:** Ràng buộc `chk_products_affiliate_fields` đảm bảo mọi sản phẩm `AFFILIATE` bắt buộc có đủ `merchant` và `affiliate_url`.

---

## 3. Từ điển Dữ liệu (Data Dictionary)

### 3.1. `roles` (Vai trò hệ thống)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID vai trò |
| `code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE`, `CHECK (code IN ('CUSTOMER', 'ADMIN'))` | Mã vai trò phân quyền |
| `description` | `VARCHAR(255)` | `NULL` | Mô tả vai trò |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo |

### 3.2. `users` (Người dùng)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID người dùng |
| `role_id` | `BIGINT` | `NOT NULL`, `FK -> roles(id) ON DELETE RESTRICT` | Vai trò người dùng |
| `email` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Email đăng nhập duy nhất |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | Mật khẩu đã băm BCrypt |
| `first_name` | `VARCHAR(100)` | `NOT NULL` | Tên |
| `last_name` | `VARCHAR(100)` | `NOT NULL` | Họ |
| `phone` | `VARCHAR(30)` | `NULL` | Số điện thoại |
| `is_active` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Trạng thái hoạt động |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm cập nhật |

### 3.3. `user_sessions` (Phiên đăng nhập & Refresh Token)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID phiên |
| `user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Chủ sở hữu phiên |
| `refresh_token_hash` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Hash SHA-256 của refresh token |
| `user_agent` | `VARCHAR(255)` | `NULL` | Thông tin trình duyệt/thiết bị |
| `ip_address` | `VARCHAR(64)` | `NULL` | Địa chỉ IP đăng nhập |
| `expires_at` | `TIMESTAMPTZ` | `NOT NULL` | Thời điểm hết hạn token |
| `revoked_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm thu hồi (logout) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo phiên |

### 3.4. `audit_logs` (Nhật ký Kiểm toán & Hành động Quan trọng)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID log |
| `actor_user_id` | `BIGINT` | `NULL`, `FK -> users(id) ON DELETE SET NULL` | Người thực hiện thao tác |
| `action` | `VARCHAR(100)` | `NOT NULL` | Mã hành động (`ORDER_CREATED`, `ORDER_CANCELLED`, `PRODUCT_UPDATED`...) |
| `entity_type` | `VARCHAR(64)` | `NOT NULL` | Loại đối tượng (`ORDER`, `PRODUCT`, `USER`) |
| `entity_id` | `VARCHAR(64)` | `NOT NULL` | ID đối tượng bị tác động |
| `metadata` | `JSONB` | `NOT NULL DEFAULT '{}'::jsonb` | Dữ liệu bổ sung (trạng thái cũ/mới, IP...) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm ghi log |

### 3.5. `addresses` (Địa chỉ giao hàng)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID địa chỉ |
| `user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Chủ sở hữu địa chỉ |
| `full_name` | `VARCHAR(150)` | `NOT NULL` | Tên người nhận |
| `street` | `VARCHAR(255)` | `NOT NULL` | Số nhà, đường, phường/xã |
| `city` | `VARCHAR(100)` | `NOT NULL` | Thành phố/Tỉnh |
| `postal_code` | `VARCHAR(30)` | `NOT NULL` | Mã bưu chính |
| `country` | `VARCHAR(100)` | `NOT NULL` | Quốc gia |
| `is_default` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Địa chỉ mặc định |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm cập nhật |

### 3.6. `categories` (Danh mục / Chapters)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID danh mục |
| `name` | `VARCHAR(100)` | `NOT NULL`, `UNIQUE` | Tên hiển thị (VD: `Tech & Setup`) |
| `slug` | `VARCHAR(120)` | `NOT NULL`, `UNIQUE` | Đường dẫn chuẩn URL |
| `description` | `TEXT` | `NULL` | Mô tả ngắn |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo |

### 3.7. `products` (Sản phẩm — `DIRECT` & `AFFILIATE`)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID sản phẩm |
| `category_id` | `BIGINT` | `NOT NULL`, `FK -> categories(id) ON DELETE RESTRICT` | Thuộc danh mục nào |
| `product_type` | `VARCHAR(20)` | `NOT NULL`, `CHECK (product_type IN ('DIRECT', 'AFFILIATE'))` | Loại sản phẩm |
| `name` | `VARCHAR(255)` | `NOT NULL` | Tên sản phẩm |
| `slug` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Slug duy nhất |
| `brand` | `VARCHAR(100)` | `NOT NULL` | Thương hiệu |
| `description` | `TEXT` | `NOT NULL` | Mô tả chi tiết / lý do tuyển chọn |
| `price` | `NUMERIC(12,2)` | `NOT NULL`, `CHECK (price >= 0)` | Giá tham khảo hoặc giá bán |
| `stock_quantity` | `INTEGER` | `NOT NULL DEFAULT 0`, `CHECK (stock_quantity >= 0)` | Tồn kho (chỉ dùng cho `DIRECT`) |
| `image_url` | `TEXT` | `NOT NULL` | Ảnh đại diện chính |
| `images` | `JSONB` | `NOT NULL DEFAULT '[]'::jsonb` | Danh sách URL các góc ảnh |
| `rating` | `NUMERIC(3,2)` | `NOT NULL DEFAULT 0.00`, `CHECK (0 <= rating <= 5)` | Điểm đánh giá trung bình |
| `num_reviews` | `INTEGER` | `NOT NULL DEFAULT 0`, `CHECK (num_reviews >= 0)` | Số lượt đánh giá |
| `is_featured` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Hiển thị nổi bật ở Hero/Spotlight |
| `merchant` | `VARCHAR(64)` | `NULL` (bắt buộc khi `AFFILIATE`) | Tên sàn (`Shopee`, `TikTok Shop`, `Amazon`, `Lazada`) |
| `affiliate_url` | `TEXT` | `NULL` (bắt buộc khi `AFFILIATE`) | Link tiếp thị liên kết |
| `highlight_tag` | `VARCHAR(64)` | `NULL` | Nhãn nổi bật trên poster (`Director Pick`, `Viral Drop`...) |
| `active` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Đang hiển thị trên storefront |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm cập nhật |

### 3.8. `carts` (Giỏ hàng — 1-to-1 với `users`)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID giỏ hàng |
| `user_id` | `BIGINT` | `NOT NULL`, `UNIQUE`, `FK -> users(id) ON DELETE CASCADE` | Chủ giỏ hàng |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm cập nhật |

### 3.9. `cart_items` (Chi tiết Giỏ hàng)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID dòng giỏ hàng |
| `cart_id` | `BIGINT` | `NOT NULL`, `FK -> carts(id) ON DELETE CASCADE` | Thuộc giỏ hàng nào |
| `product_id` | `BIGINT` | `NOT NULL`, `FK -> products(id) ON DELETE CASCADE` | Sản phẩm `DIRECT` |
| `quantity` | `INTEGER` | `NOT NULL`, `CHECK (quantity > 0)` | Số lượng mua |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm thêm |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm sửa |
| *(Composite)* | `(cart_id, product_id)` | `UNIQUE (uq_cart_items_cart_product)` | Tránh trùng lặp cùng 1 sản phẩm trong 1 giỏ |

### 3.10. `orders` (Đơn hàng `DIRECT`)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID đơn hàng |
| `user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id) ON DELETE RESTRICT` | Người đặt hàng |
| `shipping_address_id` | `BIGINT` | `NOT NULL`, `FK -> addresses(id) ON DELETE RESTRICT` | Địa chỉ giao hàng |
| `payment_method` | `VARCHAR(50)` | `NOT NULL` | Phương thức (`Stripe`, `PayPal`, `CashOnDelivery`) |
| `items_price` | `NUMERIC(12,2)` | `NOT NULL`, `CHECK (items_price >= 0)` | Tổng tiền hàng |
| `shipping_price` | `NUMERIC(12,2)` | `NOT NULL DEFAULT 0.00`, `CHECK (shipping_price >= 0)` | Phí vận chuyển |
| `tax_price` | `NUMERIC(12,2)` | `NOT NULL DEFAULT 0.00`, `CHECK (tax_price >= 0)` | Thuế VAT |
| `total_price` | `NUMERIC(12,2)` | `NOT NULL`, `CHECK (total_price >= 0)` | Tổng thanh toán cuối cùng |
| `is_paid` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Đã thanh toán hay chưa |
| `paid_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm thanh toán |
| `is_delivered` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Đã giao hàng hay chưa |
| `delivered_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm giao hàng |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'PENDING'`, `CHECK (status IN ('PENDING','CONFIRMED','SHIPPED','DELIVERED','CANCELLED'))` | Trạng thái xử lý đơn |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm tạo đơn |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Thời điểm cập nhật |

### 3.11. `order_items` (Chi tiết Đơn hàng — Snapshot giá tại thời điểm mua)
| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | ID dòng đơn hàng |
| `order_id` | `BIGINT` | `NOT NULL`, `FK -> orders(id) ON DELETE CASCADE` | Thuộc đơn hàng nào |
| `product_id` | `BIGINT` | `NOT NULL`, `FK -> products(id) ON DELETE RESTRICT` | Tham chiếu sản phẩm gốc |
| `product_name` | `VARCHAR(255)` | `NOT NULL` | Tên snapshot lúc đặt (không bị đổi khi Admin sửa sản phẩm) |
| `image_url` | `TEXT` | `NOT NULL` | Ảnh snapshot lúc đặt |
| `quantity` | `INTEGER` | `NOT NULL`, `CHECK (quantity > 0)` | Số lượng đã mua |
| `unit_price` | `NUMERIC(12,2)` | `NOT NULL`, `CHECK (unit_price >= 0)` | Đơn giá snapshot lúc đặt |
| `subtotal` | `NUMERIC(12,2)` | `NOT NULL`, `CHECK (subtotal >= 0)` | Thành tiền (`unit_price * quantity`) |

---

## 4. Danh mục Index & Lý do Đánh Index

*(Giúp PostgreSQL tìm dữ liệu tức thì bằng Index Scan thay vì quét toàn bộ bảng khi dữ liệu lớn):*

| Bảng | Tên Index | Cột đánh Index | Mục đích |
|---|---|---|---|
| `users` | `idx_users_role_id` | `(role_id)` | FK index, lọc user theo vai trò |
| `user_sessions` | `idx_user_sessions_user_id` | `(user_id)` | Lấy nhanh các phiên đang hoạt động của user |
| `user_sessions` | `idx_user_sessions_expires_at` | `(expires_at)` | Dọn dẹp định kỳ session hết hạn |
| `audit_logs` | `idx_audit_logs_actor_user_id` | `(actor_user_id)` | Tra cứu thao tác theo người thực hiện |
| `audit_logs` | `idx_audit_logs_entity` | `(entity_type, entity_id)` | Truy vết lịch sử của 1 đơn hàng/sản phẩm cụ thể |
| `audit_logs` | `idx_audit_logs_created_at` | `(created_at DESC)` | Sắp xếp nhật ký mới nhất trên Admin |
| `addresses` | `idx_addresses_user_id` | `(user_id)` | Lấy danh sách địa chỉ của khách hàng |
| `products` | `idx_products_category_id` | `(category_id)` | Lọc sản phẩm theo Chapter/Danh mục |
| `products` | `idx_products_product_type` | `(product_type)` | Tách nhanh sản phẩm `DIRECT` vs `AFFILIATE` |
| `products` | `idx_products_name` | `(name)` | Tăng tốc tìm kiếm theo tên |
| `products` | `idx_products_price` | `(price)` | Lọc khoảng giá & sắp xếp theo giá |
| `products` | `idx_products_is_featured` | `(is_featured)` | Lấy sản phẩm nổi bật cho Hero/Spotlight |
| `products` | `idx_products_active_created_at` | `(active, created_at DESC)` | Tải danh sách sản phẩm mới đang bán ở trang chủ |
| `cart_items` | `idx_cart_items_cart_id` | `(cart_id)` | Tải toàn bộ item trong giỏ hàng |
| `cart_items` | `idx_cart_items_product_id` | `(product_id)` | FK index khi kiểm tra ràng buộc sản phẩm |
| `orders` | `idx_orders_user_id` | `(user_id)` | FK index, xem đơn của khách hàng |
| `orders` | `idx_orders_shipping_address_id` | `(shipping_address_id)` | FK index |
| `orders` | `idx_orders_status` | `(status)` | Admin lọc đơn theo trạng thái (`PENDING`, `SHIPPED`...) |
| `orders` | `idx_orders_user_created_at` | `(user_id, created_at DESC)` | Hiển thị lịch sử đơn hàng cá nhân mới nhất trước |
| `order_items` | `idx_order_items_order_id` | `(order_id)` | Lấy chi tiết các món hàng thuộc 1 đơn |
| `order_items` | `idx_order_items_product_id` | `(product_id)` | FK index |

