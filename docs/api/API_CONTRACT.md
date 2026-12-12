# Hợp đồng API (API Contract) & Ma trận Phân quyền — Prostore

> Tài liệu chuẩn hóa giao tiếp giữa **Next.js Frontend** và **Spring Boot Backend** dựa trên [docs/SPEC.md](file:///d:/Du_An_Thuong_Mai_Dien_Tu/docs/SPEC.md) và [ERD.md](file:///d:/Du_An_Thuong_Mai_Dien_Tu/docs/database/ERD.md).

---

## 1. Quy ước Chung

- **Base URL:** `/api` (Nginx định tuyến `^~ /api/` vào Backend `127.0.0.1:8080`, ngoại trừ `/api/health` hoặc route nội bộ FE nếu có).
- **Đặt tên Endpoint:** Dùng danh từ số nhiều (`/api/products`, `/api/categories`, `/api/carts`, `/api/orders`, `/api/users`), tránh động từ trong CRUD cơ bản.
- **Xác thực:** JWT Bearer Token qua header `Authorization: Bearer <accessToken>` (không tin cậy header giả mạo `X-USER-ID` khi triển khai Spring Security ở Buổi 04).
- **Định dạng Tiền tệ & Thời gian:** Tiền tệ trả dạng số thập phân chính xác `BigDecimal` (khớp `NUMERIC(12,2)` trong DB); thời gian chuẩn ISO-8601 UTC (`2026-12-12T02:00:00Z`).
- **Phân trang Chuẩn (`PageResponse<T>`):**
  ```json
  {
    "content": [],
    "page": 0,
    "size": 10,
    "totalElements": 25,
    "totalPages": 3
  }
  ```

---

## 2. Chuẩn Mã HTTP & Cấu trúc JSON Lỗi Duy nhất

### 2.1. Bảng Mã Trạng thái HTTP Thống nhất
| Mã HTTP | Ý nghĩa | Khi nào sử dụng |
|---|---|---|
| `200 OK` | Thành công | Đọc dữ liệu, cập nhật, xóa thành công |
| `201 Created` | Tạo mới thành công | Đăng ký tài khoản, tạo sản phẩm, đặt đơn hàng mới |
| `400 Bad Request` | Dữ liệu / Nghiệp vụ đầu vào sai | Lỗi `@Valid`, thiếu field, `quantity <= 0`, thêm sản phẩm `AFFILIATE` vào giỏ |
| `401 Unauthorized` | Chưa xác thực | Thiếu JWT, token sai chữ ký hoặc đã hết hạn / bị revoke |
| `403 Forbidden` | Không đủ quyền (RBAC / IDOR) | `CUSTOMER` gọi `/api/admin/*`, hoặc user A xem/sửa đơn của user B |
| `404 Not Found` | Không tìm thấy tài nguyên | `id` / `slug` không tồn tại |
| `409 Conflict` | Xung đột trạng thái / trùng lặp | Email đã tồn tại khi đăng ký, hết tồn kho khi đặt hàng, hủy đơn đã `SHIPPED` |
| `422 Unprocessable Entity` | Sai quy tắc ngữ nghĩa phức tạp | Chuyển trạng thái đơn hàng không hợp lệ theo luồng `OrderStatus` |

### 2.2. 1 Cấu trúc JSON Báo lỗi Duy nhất (`ApiErrorResponse`)
Mọi phản hồi lỗi từ Backend đều bắt buộc trả đúng schema này (không lộ Java stacktrace hay chi tiết SQL):

```json
{
  "timestamp": "2026-12-12T02:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Dữ liệu đầu vào không hợp lệ",
  "path": "/api/carts/me/items",
  "fieldErrors": {
    "quantity": "Số lượng phải lớn hơn hoặc bằng 1"
  }
}
```
*(Nếu không phải lỗi theo từng field, `fieldErrors` là `null`.)*

---

## 3. Danh mục Endpoints Chi tiết

### 3.1. Authentication (`/api/auth`)
| Method | Endpoint | Quyền | Mô tả & Mã trả về |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Đăng ký tài khoản `CUSTOMER` (`201`, `400`, `409`) |
| `POST` | `/api/auth/login` | Public | Đăng nhập cấp `accessToken` + `refreshToken` (`200`, `400`, `401`) |
| `POST` | `/api/auth/refresh` | Public | Cấp lại `accessToken` từ `refreshToken` hợp lệ (`200`, `401`) |
| `POST` | `/api/auth/logout` | Authenticated | Thu hồi phiên trong `user_sessions` (`200`, `401`) |

**Mẫu `POST /api/auth/login`:**
```json
// Request
{
  "email": "user@prostore.com",
  "password": "your_password"
}

// Response 200 OK
{
  "accessToken": "<jwt_access_token>",
  "refreshToken": "<opaque_refresh_token>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": 2,
    "email": "user@prostore.com",
    "firstName": "Minh",
    "lastName": "Customer",
    "role": "CUSTOMER"
  }
}
```

### 3.2. Public Catalog (`/api/categories`, `/api/products`)
| Method | Endpoint | Quyền | Mô tả & Mã trả về |
|---|---|---|---|
| `GET` | `/api/categories` | Public | Lấy danh sách Chapter/danh mục kèm số sản phẩm (`200`) |
| `GET` | `/api/products` | Public | Lọc & phân trang: `keyword`, `category`, `productType` (`DIRECT`/`AFFILIATE`), `minPrice`, `maxPrice`, `featured`, `sort`, `page`, `size` (`200`, `400`) |
| `GET` | `/api/products/{slug}` | Public | Lấy chi tiết sản phẩm theo `slug` (`200`, `404`) |

**Mẫu `GET /api/products/{slug}`:**
```json
{
  "id": 6,
  "categoryId": 1,
  "categoryName": "Menswear & Style",
  "productType": "AFFILIATE",
  "name": "Brooks Brothers Long Sleeve Shirt",
  "slug": "brooks-brothers-long-sleeve-shirt",
  "brand": "Brooks Brothers",
  "description": "Non-iron woven Oxford with structured collar...",
  "price": 85.90,
  "stockQuantity": 0,
  "imageUrl": "/images/sample-products/p2-1.jpg",
  "images": ["/images/sample-products/p2-1.jpg", "/images/sample-products/p2-2.jpg"],
  "rating": 4.70,
  "numReviews": 94,
  "isFeatured": true,
  "merchant": "TikTok Shop",
  "affiliateUrl": "https://www.tiktok.com/shop",
  "highlightTag": "Viral Drop",
  "active": true
}
```

### 3.3. Profile & Addresses (`/api/users/me`)
| Method | Endpoint | Quyền | Mô tả & Mã trả về |
|---|---|---|---|
| `GET` | `/api/users/me` | `CUSTOMER`, `ADMIN` | Lấy thông tin tài khoản hiện tại (`200`, `401`) |
| `PUT` | `/api/users/me` | `CUSTOMER`, `ADMIN` | Cập nhật `firstName`, `lastName`, `phone` (`200`, `400`, `401`) |
| `GET` | `/api/users/me/addresses` | `CUSTOMER`, `ADMIN` | Danh sách địa chỉ giao hàng của bản thân (`200`, `401`) |
| `POST` | `/api/users/me/addresses` | `CUSTOMER`, `ADMIN` | Thêm địa chỉ giao hàng mới (`201`, `400`, `401`) |

### 3.4. Carts (`/api/carts/me` — Chỉ dành cho sản phẩm `DIRECT`)
| Method | Endpoint | Quyền | Mô tả & Mã trả về |
|---|---|---|---|
| `GET` | `/api/carts/me` | `CUSTOMER` | Lấy giỏ hàng hiện tại của user từ JWT (`200`, `401`) |
| `POST` | `/api/carts/me/items` | `CUSTOMER` | Thêm/cộng dồn sản phẩm `DIRECT`; trả `400` nếu `AFFILIATE` hoặc vượt tồn kho (`200`, `400`, `401`, `404`) |
| `PATCH` | `/api/carts/me/items/{itemId}` | `CUSTOMER` | Cập nhật số lượng item thuộc giỏ của mình (`200`, `400`, `401`, `403`, `404`) |
| `DELETE` | `/api/carts/me/items/{itemId}` | `CUSTOMER` | Xóa 1 item khỏi giỏ (`200`, `401`, `403`, `404`) |
| `DELETE` | `/api/carts/me` | `CUSTOMER` | Xóa sạch toàn bộ giỏ hàng (`200`, `401`) |

**Mẫu `POST /api/carts/me/items`:**
```json
// Request
{
  "productId": 1,
  "quantity": 2
}

// Response 200 OK
{
  "cartId": 1,
  "items": [
    {
      "itemId": 10,
      "productId": 1,
      "productName": "Polo Sporting Stretch Shirt",
      "imageUrl": "/images/sample-products/p1-1.jpg",
      "quantity": 2,
      "unitPrice": 59.99,
      "subtotal": 119.98
    }
  ],
  "itemsPrice": 119.98,
  "shippingPrice": 0.00,
  "taxPrice": 18.00,
  "totalPrice": 137.98
}
```

### 3.5. Orders (`/api/orders`)
| Method | Endpoint | Quyền | Mô tả & Mã trả về |
|---|---|---|---|
| `POST` | `/api/orders` | `CUSTOMER` | Đặt hàng nguyên tử (`@Transactional`): tạo đơn + trừ kho + dọn giỏ (`201`, `400`, `401`, `409`) |
| `GET` | `/api/orders/me` | `CUSTOMER` | Lịch sử đơn hàng của chính user (`200`, `401`) |
| `GET` | `/api/orders/{id}` | `CUSTOMER` (chính chủ), `ADMIN` | Chi tiết đơn hàng (`200`, `401`, `403`, `404`) |
| `PUT` | `/api/orders/{id}/pay` | `CUSTOMER` (chính chủ), `ADMIN` | Đánh dấu đã thanh toán (`200`, `401`, `403`, `404`, `409`) |
| `POST` | `/api/orders/{id}/cancel` | `CUSTOMER` (chính chủ), `ADMIN` | Hủy đơn khi `PENDING`/`CONFIRMED` và hoàn lại `stockQuantity` (`200`, `401`, `403`, `404`, `409`) |

**Mẫu `POST /api/orders`:**
```json
// Request
{
  "shippingAddressId": 1,
  "paymentMethod": "Stripe"
}

// Response 201 Created
{
  "id": 105,
  "status": "PENDING",
  "paymentMethod": "Stripe",
  "itemsPrice": 119.98,
  "shippingPrice": 0.00,
  "taxPrice": 18.00,
  "totalPrice": 137.98,
  "isPaid": false,
  "paidAt": null,
  "isDelivered": false,
  "deliveredAt": null,
  "createdAt": "2026-12-12T02:10:00Z",
  "items": [
    {
      "id": 201,
      "productId": 1,
      "productName": "Polo Sporting Stretch Shirt",
      "imageUrl": "/images/sample-products/p1-1.jpg",
      "quantity": 2,
      "unitPrice": 59.99,
      "subtotal": 119.98
    }
  ]
}
```

### 3.6. Admin Management (`/api/admin/*`) & Healthcheck
| Method | Endpoint | Quyền | Mô tả & Mã trả về |
|---|---|---|---|
| `POST` | `/api/admin/products` | `ADMIN` | Tạo sản phẩm `DIRECT` hoặc `AFFILIATE` (`201`, `400`, `401`, `403`, `409`) |
| `PUT` | `/api/admin/products/{id}` | `ADMIN` | Cập nhật sản phẩm (`200`, `400`, `401`, `403`, `404`) |
| `DELETE` | `/api/admin/products/{id}` | `ADMIN` | Xóa / vô hiệu hóa sản phẩm (`200`, `401`, `403`, `404`, `409`) |
| `GET` | `/api/admin/orders` | `ADMIN` | Danh sách toàn bộ đơn hàng có lọc `status` & phân trang (`200`, `401`, `403`) |
| `PATCH` | `/api/admin/orders/{id}/status` | `ADMIN` | Chuyển trạng thái đơn theo state machine (`CONFIRMED`, `SHIPPED`, `DELIVERED`) (`200`, `400`, `401`, `403`, `404`, `422`) |
| `GET` | `/api/admin/users` | `ADMIN` | Danh sách tài khoản người dùng (`200`, `401`, `403`) |
| `PATCH` | `/api/admin/users/{id}/role` | `ADMIN` | Đổi vai trò/trạng thái kích hoạt user (`200`, `400`, `401`, `403`, `404`) |
| `GET` | `/api/admin/audit-logs` | `ADMIN` | Xem nhật ký kiểm toán hệ thống (`200`, `401`, `403`) |
| `GET` | `/actuator/health` | Public | Kiểm tra trạng thái sống của Backend & PostgreSQL (`200`, `503`) |

---

## 4. Ma trận Phân quyền (RBAC Matrix)

> **Quy tắc Kiểm thử Bảo mật (Buổi 04 & Buổi 08):** Mọi ô đánh dấu `❌ 401` hoặc `❌ 403` đều phải có automated test case kiểm chứng tương ứng.

| Nhóm / Endpoint | `GUEST` | `CUSTOMER` | `ADMIN` |
|---|---|---|---|
| `POST /api/auth/register`, `/login`, `/refresh` | ✅ `200/201` | ✅ `200` | ✅ `200` |
| `POST /api/auth/logout` | ❌ `401` | ✅ `200` | ✅ `200` |
| `GET /api/categories`, `GET /api/products/**`, `/actuator/health` | ✅ `200` | ✅ `200` | ✅ `200` |
| `GET/PUT /api/users/me`, `GET/POST /api/users/me/addresses` | ❌ `401` | 🔒 `200/201` (của mình) | 🔒 `200/201` (của mình) |
| `GET/POST/PATCH/DELETE /api/carts/me/**` | ❌ `401` | 🔒 `200` (chỉ `DIRECT` của mình) | ❌ `403` (hoặc tùy cấu hình mua thử) |
| `POST /api/orders`, `GET /api/orders/me` | ❌ `401` | 🔒 `200/201` (của mình) | ❌ `403` (hoặc dùng tài khoản Customer) |
| `GET /api/orders/{id}`, `PUT /api/orders/{id}/pay`, `POST /api/orders/{id}/cancel` | ❌ `401` | 🔒 `200` (của mình; `403` nếu IDOR) | ✅ `200` (mọi đơn) |
| `POST/PUT/DELETE /api/admin/products/**` | ❌ `401` | ❌ `403 Forbidden` | ✅ `200/201` |
| `GET /api/admin/orders`, `PATCH /api/admin/orders/{id}/status` | ❌ `401` | ❌ `403 Forbidden` | ✅ `200` |
| `GET /api/admin/users`, `PATCH /api/admin/users/{id}/role` | ❌ `401` | ❌ `403 Forbidden` | ✅ `200` |
| `GET /api/admin/audit-logs` | ❌ `401` | ❌ `403 Forbidden` | ✅ `200` |

