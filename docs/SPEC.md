# Đặc tả Hệ thống: Prostore — E-Commerce Fullstack & Cinematic Affiliate Showroom

> **Tài liệu GĐ1 (Buổi 02):** Khóa phạm vi nghiệp vụ, vai trò người dùng, mô hình sản phẩm, các luồng trọng yếu và chỉ tiêu phi chức năng trước khi thiết kế ERD/API Contract (Buổi 03) và triển khai tính năng.

---

## 1. Tổng quan & Kiến trúc Mục tiêu (P0)

### 1.1. Bài toán Hệ thống Giải quyết
- **Prostore** kết hợp hai nhu cầu thực tế trên một nền tảng thống nhất:
  1. **Cinematic Affiliate Showroom:** Thu hút người xem từ video ngắn (TikTok/Reels) bằng giao diện trình diễn sản phẩm kiểu điện ảnh (60fps, Dark Cinema, song ngữ EN/VI), phân loại đa ngành (*Menswear & Style*, *Tech & Setup*, *Audio & Gear*, *Lifestyle & EDC*) và chuyển đổi nhanh sang các sàn thương mại điện tử uy tín.
  2. **E-Commerce Fullstack & DevSecOps:** Vận hành luồng bán hàng trực tiếp hoàn chỉnh với giỏ hàng, kiểm tra tồn kho, đặt hàng nguyên tử (`@Transactional`), phân quyền RBAC thực chất tại server, đóng gói Docker non-root và CI/CD tự động.

### 1.2. Kiến trúc Mục tiêu Chốt ở P0
```text
Cloudflare (HTTPS / WAF)
        │
        ▼
Host Nginx trên Ubuntu VPS (443 Origin CA)
   ├── /api/*        ──► Spring Boot Backend (127.0.0.1:8080) ──► PostgreSQL (backend-net:5432, KHÔNG PUBLIC)
   └── /*            ──► Next.js Frontend (127.0.0.1:3000) ──► gọi REST API Spring Boot (JWT)
```
- **Single Source of Truth:** **Backend Spring Boot** là tầng duy nhất kết nối và ghi/đọc PostgreSQL; **Next.js Frontend** giao tiếp với dữ liệu nghiệp vụ thông qua REST API của Spring Boot xác thực bằng **JWT** (không duy trì kết nối Prisma song song cho nghiệp vụ P0).
- **Cô lập hạ tầng:** PostgreSQL chỉ nằm trong mạng nội bộ `backend-net`, tuyệt đối không mở port `5432` ra host/Internet.

### 1.3. Phân tách Rạch ròi 2 Loại Sản phẩm (`productType`)

Mỗi bản ghi sản phẩm bắt buộc thuộc **1 trong 2 loại** sau (`productType IN ('AFFILIATE', 'DIRECT')`):

| Thuộc tính / Hành vi | `AFFILIATE` (Tiếp thị liên kết) | `DIRECT` (Bán trực tiếp) |
|---|---|---|
| **Trường bắt buộc** | `affiliateUrl`, `merchant` (`Shopee`, `TikTok Shop`, `Lazada`, `Amazon`) | `price > 0`, `stockQuantity >= 0` |
| **CTA chính trên UI** | Nút **"Buy on [Merchant]"** (`target="_blank" rel="noopener noreferrer sponsored"`) | Nút **"Add to Cart"** |
| **Giỏ hàng (`Cart`)** | **CẤM** — Không thêm vào giỏ (`POST /api/cart` trả `400 Bad Request`) | Được phép thêm/tăng/giảm/xóa trong giỏ |
| **Tồn kho & Checkout** | Không quản lý tồn kho, không qua Checkout | Kiểm tra tồn kho, đi trọn Checkout 4 bước & `@Transactional` |

---

## 2. Benchmark 2 Sản phẩm Thương mại Thật

| Sản phẩm tham khảo | Điểm hay học hỏi cho Prostore | Áp dụng cụ thể vào UI/UX |
|---|---|---|
| **COS (`cos.com`)** | Bố cục Editorial Lookbook tối giản; lưới sản phẩm tỷ lệ `3:4`/`4:5` thoáng mắt; hover đổi góc ảnh thứ 2; trang chi tiết giữ cột mua hàng sticky (`lg:sticky`); typography tiết chế làm nổi bật chất liệu sản phẩm. | Áp dụng cho `HeroShowcase`, `ProductCard` (hover swap ảnh #2 + pill `Quick view`), `ProductDetailsPage` sticky buy box. |
| **LTK (`shopltk.com`) / Huckberry (`huckberry.com`)** | Phân loại sản phẩm đa ngành theo chủ đề (*Chapters*); hiển thị rõ nhãn sàn bán (`merchant`) & highlight tag; cho phép người dùng từ mạng xã hội xem và nhấp link mua ngay không bị chặn bởi màn hình bắt buộc đăng nhập. | Áp dụng cho `AffiliateCatalog` (lọc Chapter tức thì không reload), badge sàn trên poster card, `DirectorsCut` spotlight và luồng `GUEST` chuyển đổi thẳng link Affiliate. |

> **Lưu mẫu UI:** Ảnh chụp màn hình các trang chính (Trang chủ, Chi tiết sản phẩm, Lọc danh mục) của 2 mẫu tham khảo lưu tại `docs/architecture/benchmarks/`.

---

## 3. Vai trò Người dùng (Actors) & Phép thử Xóa Vai trò (Phạm vi P0)

| Vai trò | Mô tả | Quyền hạn thực chất ở P0 | Kết quả Phép thử Xóa Vai trò |
|---|---|---|---|
| **`GUEST`** | Khách vãng lai (chủ yếu từ TikTok/Reels) | Duyệt Showroom điện ảnh, chuyển EN/VI & Dark/Light, lọc Chapter, tìm kiếm/lọc/phân trang `/search`, xem chi tiết sản phẩm, **nhấp link mua `AFFILIATE`**, đăng ký/đăng nhập. | **Không thể xóa:** Xóa `GUEST` làm đứt toàn bộ phễu traffic TikTok vào xem sản phẩm, nhấp link Affiliate và đăng ký tài khoản mới. |
| **`CUSTOMER`** | Khách hàng đã đăng nhập JWT | Mọi quyền `GUEST` + quản lý giỏ hàng (`DIRECT`), Checkout 4 bước, đặt hàng nguyên tử, xem danh sách & chi tiết đơn của chính mình, thanh toán/hủy đơn (`PENDING`/`CONFIRMED`), cập nhật hồ sơ & địa chỉ cá nhân. *(Không gồm đánh giá sản phẩm — chuyển sang Phase 2).* | **Không thể xóa:** Xóa `CUSTOMER` làm đứt toàn bộ luồng giao dịch mua hàng `DIRECT`, checkout và theo dõi đơn hàng. |
| **`ADMIN`** | Chủ kênh / Quản trị viên | Mọi quyền xem cơ bản + CRUD sản phẩm (`DIRECT` & `AFFILIATE`), cập nhật tồn kho & link sàn Affiliate, xem toàn bộ đơn hàng và chuyển trạng thái (`CONFIRMED → SHIPPED → DELIVERED`), quản lý danh sách/quyền tài khoản, xem thống kê cơ bản. | **Không thể xóa:** Xóa `ADMIN` làm đứt toàn bộ luồng nhập sản phẩm, cập nhật link Affiliate và vận hành giao nhận đơn hàng. |

---

## 4. Danh sách 22 Yêu cầu Chức năng (Functional Requirements)

### 4.1. MVP Bắt buộc — P0 (15 FRs)
- **`FR-01` Storefront Điện ảnh 4 Hồi:** Hiển thị Hero widescreen (`HeroShowcase`), lưới đa ngành theo Chapter (`AffiliateCatalog`), khối spotlight (`DirectorsCut`) và dải cam kết (`IconBoxes`), hỗ trợ Dark Cinema / Light Atelier và song ngữ EN/VI.
- **`FR-02` Tìm kiếm & Lọc Sản phẩm (`/search`):** Hỗ trợ tìm theo từ khóa, lọc theo danh mục (Chapter), khoảng giá, loại sản phẩm (`DIRECT`/`AFFILIATE`), sắp xếp (`newest`, `lowest`, `highest`, `rating`) và phân trang.
- **`FR-03` Chi tiết Sản phẩm Phân nhánh Hành động:** Hiển thị gallery đa ảnh, mô tả, giá, trạng thái; hiển thị nút `Buy on [Merchant]` + Affiliate disclosure nếu là `AFFILIATE`, hoặc nút `Add to Cart` nếu là `DIRECT`.
- **`FR-04` Xác thực JWT & Tài khoản (`/api/auth/*`):** Đăng ký tài khoản mới (`CUSTOMER`), đăng nhập cấp JWT token, băm mật khẩu bằng `BCrypt`, đăng xuất và chống Open Redirect (`getSafeCallbackUrl`).
- **`FR-05` Phân quyền RBAC & Chống IDOR ở Backend:** Bảo vệ endpoint bằng Spring Security (`@PreAuthorize`) và kiểm tra quyền sở hữu tài nguyên (`order.userId == currentUser.id`) trên mọi thao tác đọc/ghi cá nhân.
- **`FR-06` Hồ sơ & Địa chỉ Giao hàng (`CUSTOMER`):** Cho phép khách hàng xem/cập nhật thông tin cá nhân và địa chỉ giao hàng mặc định.
- **`FR-07` Giỏ hàng Sản phẩm `DIRECT` (`/api/cart`):** Xem giỏ hàng, thêm/cập nhật số lượng, xóa item, tự tính tổng tiền; kiểm tra `stockQuantity` và từ chối nếu là sản phẩm `AFFILIATE` (`400 Bad Request`).
- **`FR-08` Quy trình Checkout 4 Bước:** Địa chỉ giao hàng (`Shipping`) → Phương thức thanh toán (`Payment Method`) → Xác nhận đơn (`Place Order`) → Chi tiết đơn (`Order Details`).
- **`FR-09` Đặt hàng Nguyên tử (`POST /api/orders`):** Bọc toàn bộ trong `@Transactional`: xác thực giỏ hàng `DIRECT` không rỗng → kiểm tra & trừ `stockQuantity` → tạo `Order` & `OrderItems` → xóa sạch giỏ hàng (rollback tự động nếu thiếu hàng hoặc có lỗi).
- **`FR-10` Lịch sử & Chi tiết Đơn hàng Cá nhân:** `CUSTOMER` xem danh sách đơn đã đặt (`/api/orders/mine`) và chi tiết từng đơn (`/api/orders/{id}`).
- **`FR-11` Thanh toán & Hủy Đơn Hoàn kho:** Cập nhật trạng thái đã thanh toán (`PUT /api/orders/{id}/pay`) và cho phép hủy đơn (`CANCELLED`) khi đang ở trạng thái `PENDING` hoặc `CONFIRMED` kèm hoàn trả `stockQuantity`.
- **`FR-12` Quản trị Sản phẩm & Link Affiliate (`ADMIN`):** Thêm/sửa/xóa sản phẩm (`DIRECT` hoặc `AFFILIATE`), cấu hình `stockQuantity`, `merchant`, `affiliateUrl`, `highlightTag` (`/api/admin/products/*`).
- **`FR-13` Quản trị Vòng đời Đơn hàng (`ADMIN`):** Xem danh sách mọi đơn hàng, chuyển trạng thái hợp lệ (`PENDING → CONFIRMED → SHIPPED → DELIVERED`), xóa đơn test/hủy (`/api/admin/orders/*`).
- **`FR-14` Quản trị Người dùng (`ADMIN`):** Xem danh sách người dùng, cập nhật vai trò/thông tin qua DTO an toàn (chống Mass Assignment).
- **`FR-15` Healthcheck, Validation & Error Masking:** Cung cấp `/actuator/health` & `/api/health`; validate toàn bộ input (`Zod v4` ở FE, `@Valid` ở BE); chuẩn hóa 1 format JSON lỗi (`ApiErrorResponse`) qua `GlobalExceptionHandler` và không lộ stacktrace/SQL.

### 4.2. Mở rộng — Phase 2 / P1 (7 FRs)
- **`FR-16`** Ghi nhận & thống kê lượt click link Affiliate theo sản phẩm và sàn (`affiliate_clicks`).
- **`FR-17`** Đánh giá và xếp hạng sao sản phẩm (`CUSTOMER` đã mua hàng).
- **`FR-18`** Tích hợp thanh toán trực tuyến live qua Stripe Webhook & PayPal.
- **`FR-19`** Biểu đồ doanh thu theo tháng (`recharts`) trên trang Admin Overview.
- **`FR-20`** Gửi email biên lai xác nhận đơn hàng tự động (Resend).
- **`FR-21`** Đa ngôn ngữ động cho tên/mô tả sản phẩm lưu từ Database (EN/VI).
- **`FR-22`** Danh sách sản phẩm yêu thích (Wishlist) cho `CUSTOMER`.

### 4.3. Loại khỏi Phạm vi — Out of Scope (4 mục)
- **`OOS-01`** Hệ thống đa nhà bán hàng (Multi-vendor Marketplace / Seller Portal).
- **`OOS-02`** Chat trực tuyến thời gian thực (WebSocket Live Chat).
- **`OOS-03`** Tự động crawl/đồng bộ giá và tồn kho thời gian thực từ API Shopee/TikTok Shop.
- **`OOS-04`** Ứng dụng di động Native (iOS / Android).

---

## 5. Đặc tả 6 Luồng Nghiệp vụ Trọng yếu (Use Cases)

### `UC-01`: Khám phá Showroom & Chuyển đổi Link `AFFILIATE`
- **Actor:** `GUEST` / `CUSTOMER`
- **Điều kiện tiên quyết:** Trang chủ `/` hoặc `/search` đang hoạt động.
- **Luồng chính:**
  1. Người dùng vào trang chủ xem Hero Showcase và danh sách sản phẩm tuyển chọn.
  2. Người dùng bấm chọn một Chapter (ví dụ `Tech & Setup`) hoặc chuyển ngôn ngữ `EN | VI`.
  3. Hệ thống lọc hiển thị các sản phẩm thuộc Chapter đã chọn không reload trang.
  4. Người dùng bấm vào thẻ sản phẩm `AFFILIATE` hoặc nút `Buy on Shopee` / `TikTok Shop`.
  5. Hệ thống mở liên kết `affiliateUrl` trong tab mới (`rel="noopener noreferrer sponsored"`).
- **Luồng thay thế:** Người dùng vào `/search`, nhập từ khóa, lọc giá, sắp xếp rồi bấm vào trang chi tiết `/product/[slug]` để đọc mô tả trước khi bấm link Affiliate.
- **Luồng ngoại lệ:**
  - *Mất kết nối DB khi xem demo:* Backend/Frontend trả mã lỗi `503` hoặc hiển thị thông báo tải lại rõ ràng (không sập trang trắng).
  - *Sản phẩm không tồn tại:* Truy cập slug sai trả trang `404 Not Found` kèm nút quay về trang chủ.
  - *Sản phẩm `AFFILIATE` thiếu `affiliateUrl`:* Vô hiệu hóa nút mua sàn và hiển thị thông báo tạm ngưng liên kết.

### `UC-02`: Đăng ký & Đăng nhập JWT
- **Actor:** `GUEST`
- **Điều kiện tiên quyết:** Người dùng chưa có phiên đăng nhập hợp lệ.
- **Luồng chính:**
  1. Người dùng mở `/sign-up` (hoặc `/sign-in`), nhập `name`, `email`, `password` hợp lệ.
  2. Frontend validate form bằng Zod và gửi request tới `POST /api/auth/register` (hoặc `/api/auth/login`).
  3. Backend kiểm tra trùng email (khi đăng ký), xác thực `BCrypt` (khi đăng nhập), cấp JWT token.
  4. Frontend lưu phiên an toàn (`httpOnly` cookie / NextAuth session) và chuyển hướng về `callbackUrl` hợp lệ.
- **Luồng thay thế:** Nếu `callbackUrl` hợp lệ thuộc route bảo vệ (ví dụ `/place-order`), điều hướng thẳng về trang đó sau khi đăng nhập.
- **Luồng ngoại lệ:**
  - *Dữ liệu sai định dạng:* Trả `400 Bad Request` kèm thông báo lỗi từng trường.
  - *Email đã tồn tại khi đăng ký:* Trả `409 Conflict` ("Email đã được sử dụng").
  - *Sai mật khẩu hoặc không tìm thấy tài khoản:* Trả `401 Unauthorized` chung chung ("Email hoặc mật khẩu không đúng", không tiết lộ email nào tồn tại).
  - *Vượt quá Rate Limit (`/api/auth/*` > 10 req/phút/IP):* Nginx trả `429 Too Many Requests`.
  - *`callbackUrl` chứa domain ngoài (`https://evil.com`):* `getSafeCallbackUrl` ép về `/` để chặn Open Redirect.

### `UC-03`: Quản lý Giỏ hàng Sản phẩm `DIRECT`
- **Actor:** `CUSTOMER`
- **Điều kiện tiên quyết:** Đã đăng nhập JWT; sản phẩm mục tiêu có `productType = DIRECT`.
- **Luồng chính:**
  1. Khách hàng mở trang chi tiết sản phẩm `DIRECT` và bấm `Add to Cart`.
  2. Frontend gửi `POST /api/cart` kèm `productId` và `quantity` + JWT token.
  3. Backend xác định `userId` từ JWT, kiểm tra sản phẩm tồn tại, là loại `DIRECT` và `stockQuantity >= requestedQty`.
  4. Backend lưu/cộng dồn `CartItem`, tính lại tổng tiền và trả `200 OK` kèm `CartResponse`.
  5. Giao diện cập nhật số lượng trên giỏ hàng và hiện Toast xác nhận.
- **Luồng thay thế:** Tại trang `/cart`, khách hàng bấm `-` / `+` hoặc xóa item (`DELETE /api/cart/{itemId}`), tổng tiền tự động cập nhật theo thời gian thực.
- **Luồng ngoại lệ:**
  - *Chưa đăng nhập:* Backend trả `401 Unauthorized`; UI chuyển hướng về `/sign-in?callbackUrl=...`.
  - *Cố thêm sản phẩm `AFFILIATE` vào giỏ:* Backend từ chối với `400 Bad Request` ("Sản phẩm Affiliate chỉ hỗ trợ mua qua liên kết sàn").
  - *Số lượng yêu cầu vượt tồn kho hoặc `quantity <= 0`:* Backend trả `400 Bad Request` ("Tồn kho không đủ"); UI hiển thị Toast lỗi và không cộng số lượng.

### `UC-04`: Checkout 4 Bước & Đặt hàng Nguyên tử (`placeOrder`)
- **Actor:** `CUSTOMER`
- **Điều kiện tiên quyết:** Giỏ hàng có ít nhất 1 sản phẩm `DIRECT`; người dùng đã đăng nhập.
- **Luồng chính:**
  1. Khách hàng đi qua `/shipping-address` (nhập/xác nhận địa chỉ) → `/payment-method` (chọn phương thức thanh toán) → `/place-order`.
  2. Khách hàng kiểm tra tóm tắt đơn và bấm `Place Order`.
  3. Backend thực thi `POST /api/orders` trong `@Transactional`: tạo `Order` (`PENDING`) + `OrderItems` → kiểm tra & trừ `stockQuantity` từng sản phẩm → xóa sạch `CartItem`.
  4. Backend trả `201 Created` kèm `OrderResponse`; Frontend điều hướng sang `/order/{id}`.
- **Luồng thay thế:** Khách hàng quay lại bước trước để sửa địa chỉ hoặc đổi phương thức thanh toán trước khi bấm `Place Order`.
- **Luồng ngoại lệ:**
  - *Giỏ hàng trống hoặc thiếu địa chỉ/phương thức thanh toán:* Trả `400 Bad Request` và điều hướng về bước bị thiếu (`/cart`, `/shipping-address`, `/payment-method`).
  - *Hai khách đặt cùng lúc dẫn tới hết tồn kho ở sản phẩm thứ N:* Transaction **rollback toàn bộ** (không tạo `Order`, không trừ kho các sản phẩm trước đó, không xóa giỏ hàng), trả `409 Conflict` / `400 Bad Request`.
  - *Lỗi kết nối DB/mạng khi đang submit:* Nút `Place Order` khóa chống double-click khi `isPending`, rollback transaction ở server và hiện Toast báo lỗi thân thiện.

### `UC-05`: Xem Chi tiết, Thanh toán & Hủy Đơn hàng
- **Actor:** `CUSTOMER`, `ADMIN`
- **Điều kiện tiên quyết:** Đơn hàng `orderId` tồn tại; người dùng đã đăng nhập.
- **Luồng chính:**
  1. Người dùng truy cập `/order/{id}` (`GET /api/orders/{id}`).
  2. Backend kiểm tra quyền sở hữu (`order.userId == currentUser.id` hoặc role `ADMIN`), trả `200 OK` kèm chi tiết đơn hàng.
  3. Nếu chưa thanh toán và bấm xác nhận thanh toán (`PUT /api/orders/{id}/pay`), Backend cập nhật `isPaid = true`, `paidAt = now()`.
  4. Nếu đơn ở trạng thái `PENDING` hoặc `CONFIRMED` và khách bấm hủy đơn, Backend đổi trạng thái thành `CANCELLED` và cộng hoàn lại `stockQuantity` trong `@Transactional`.
- **Luồng thay thế:** `ADMIN` xem chi tiết mọi đơn hàng của khách để kiểm tra thông tin giao nhận.
- **Luồng ngoại lệ:**
  - *IDOR — `CUSTOMER` cố truy cập hoặc thanh toán/hủy đơn của user khác:* Backend trả `403 Forbidden`.
  - *Không tìm thấy `orderId`:* Trả `404 Not Found`.
  - *Cố hủy đơn đã chuyển sang `SHIPPED` hoặc `DELIVERED`:* Backend chặn và trả `409 Conflict` ("Không thể hủy đơn hàng đã xuất kho/đã giao").

### `UC-06`: Quản trị Sản phẩm & Vòng đời Đơn hàng
- **Actor:** `ADMIN`
- **Điều kiện tiên quyết:** Đã đăng nhập với JWT mang vai trò `ADMIN`.
- **Luồng chính:**
  1. Admin vào `/admin/products`, điền form tạo/sửa sản phẩm (`DIRECT` với tồn kho hoặc `AFFILIATE` với `merchant` + `affiliateUrl`).
  2. Backend kiểm tra `@PreAuthorize("hasRole('ADMIN')")` và `@Valid` DTO, lưu vào PostgreSQL (`201 Created` / `200 OK`).
  3. Admin vào `/admin/orders`, chọn đơn đang `PENDING`/`CONFIRMED`/`SHIPPED` và cập nhật trạng thái kế tiếp (`CONFIRMED → SHIPPED → DELIVERED`).
- **Luồng thay thế:** Admin vào `/admin/users` xem danh sách tài khoản hoặc cập nhật thông tin người dùng qua `UserUpsertRequest`.
- **Luồng ngoại lệ:**
  - *`CUSTOMER` hoặc `GUEST` gọi `/api/admin/*` hoặc mở `/admin/*`:* Backend trả `403 Forbidden` (hoặc `401` nếu chưa đăng nhập); Frontend từ chối truy cập.
  - *Thiếu `affiliateUrl` khi tạo sản phẩm `AFFILIATE` hoặc `price < 0`:* `@Valid` trả `400 Bad Request` kèm `fieldErrors`.
  - *Chuyển trạng thái đơn sai quy trình (ví dụ `PENDING` nhảy thẳng `DELIVERED` hoặc sửa đơn đã `CANCELLED`):* Backend trả `409 Conflict`.

---

## 6. Yêu cầu Phi chức năng Định lượng (Measurable NFRs)

| Nhóm | Chỉ tiêu đo lường | Ngưỡng bắt buộc |
|---|---|---|
| **Hiệu năng API** | Thời gian phản hồi REST API (p95) | `< 300ms` (truy vấn danh sách/chi tiết); `< 500ms` (`placeOrder` transaction) |
| **Tải đồng thời** | Số request đồng thời (`POST`/`GET`) | Chịu tải tối thiểu `50 concurrent requests` với tỷ lệ lỗi `< 1%` |
| **Tốc độ Frontend** | TTFB trang chủ & LCP | `TTFB < 500ms`; `LCP < 2.5s`; `CLS < 0.05` |
| **Chất lượng Web** | Google Lighthouse Score (Desktop & Mobile) | Performance `≥ 90`, Accessibility `≥ 90`, Best Practices `≥ 90` |
| **Độ mượt Motion** | Tốc độ khung hình animation | Duy trì `60fps` (chỉ animate `transform`, `opacity`), hỗ trợ `prefers-reduced-motion` |
| **Bảo mật Ứng dụng** | Mã hóa, Chống brute-force & Lỗ hổng | Mật khẩu `BCrypt ≥ 10 rounds`; Rate Limit `/api/auth/*` ở `10 req/phút/IP`; `0` secret trên Gitleaks; `0` CVE `CRITICAL/HIGH` có bản vá trên Trivy |
| **Cô lập Hạ tầng** | Network & Container Hardening | PostgreSQL `5432` không publish ra ngoài; Backend/Frontend chạy `non-root` (`spring:spring`, `nextjs`), bind chỉ `127.0.0.1` |
| **Sẵn sàng & Phục hồi** | Uptime, Backup & Rollback | Uptime `≥ 99.5%`; Backup DB tự động hằng ngày (`RPO ≤ 24h`); Rollback phiên bản lỗi (`RTO ≤ 15 phút`); Log rotation `10m × 3` |
| **Chất lượng Mã nguồn** | Static Analysis & CI Gate | `npx tsc --noEmit` = `0 errors`; `npm run lint` = `0 errors, 0 warnings`; CI Gate xanh `100%` trước khi merge vào `main` |

