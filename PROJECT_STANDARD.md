# QUY CHUẨN DỰ ÁN: PROSTORE - FULLSTACK E-COMMERCE + DEVSECOPS

> **Dành cho AI & Nhà phát triển:** Đây là bộ yêu cầu quy chuẩn bắt buộc mà dự án **Prostore (Thương mại điện tử)** phải đạt được. Toàn bộ dự án do **một người** thực hiện toàn diện (Frontend, Backend, Database, Hạ tầng, CI/CD, Bảo mật, Tài liệu). Không phân vai, không chia người, đảm bảo tính liền mạch và kỷ luật kỹ thuật cao nhất.
>
> **Thông tin định danh dự án:**
> - Tên ứng dụng (`<APP>`): `prostore`
> - Tên miền dự kiến (`<DOMAIN>`): `prostore.shop` (hoặc cấu hình local qua header `Host: prostore.local`)
> - Container Registry (`<REGISTRY>`): `ghcr.io/<github-username>/prostore` (hoặc Docker Hub)

---

## 0. Phân loại mức độ ưu tiên

| Mức | Ý nghĩa | Tiêu chuẩn thực thi |
|---|---|---|
| **P0** | Bắt buộc, thiếu là chưa đạt | Làm trước, làm đủ, kiểm thử nghiêm ngặt trước khi sang bước sau |
| **P1** | Khuyến khích, chuẩn hóa doanh nghiệp | Thực hiện sau khi P0 chạy ổn định, không làm gián đoạn luồng P0 |
| **P2** | Mở rộng, tối ưu nâng cao | Thực hiện cuối cùng, phải giải thích rõ trade-off kỹ thuật |

**Quy trình chuẩn:** Phân tích yêu cầu → Thiết kế (ERD, API) → Phát triển Backend/Frontend → Kiểm thử → Docker hóa & CI/CD → Triển khai VPS & Cloudflare → Nghiệm thu & Bàn giao.

---

## 1. Nguyên tắc cốt lõi bắt buộc (P0)

- [ ] **Bảo mật tuyệt đối:** Không lưu mật khẩu, token, secret key trong Git repository. Tất cả dùng biến môi trường (`.env`), secrets management và cung cấp file `.env.example` không chứa dữ liệu thật.
- [ ] **Cô lập Database:** Cơ sở dữ liệu PostgreSQL **tuyệt đối không mở cổng (5432) ra ngoài Internet**. Chỉ giao tiếp qua mạng nội bộ Docker network (`backend-net`).
- [ ] **An toàn dữ liệu:** Không xóa volume DB hoặc chạy thử nghiệm phá hoại trên dữ liệu thật. Mọi bài test dùng **dữ liệu giả lập (seed data)**.
- [ ] **Bằng chứng kiểm chứng:** Trạng thái "Đã chạy được" bắt buộc đi kèm bằng chứng: câu lệnh thực thi, log, kết quả JSON hoặc ảnh chụp màn hình.
- [ ] **Tính minh bạch kỹ thuật:** Mọi công nghệ, thư viện sử dụng phải nêu rõ lý do và phiên bản cụ thể trong `README.md`.
- [ ] **Kỷ luật Git:** Mọi thay đổi đều đi qua nhánh (`feature/...`, `fix/...`) và Pull Request (PR), không push trực tiếp lên `main`, không sửa code hay config trực tiếp trên VPS.

---

## 2. Công nghệ và hạ tầng tham chiếu

### 2.1. Tech Stack chuẩn hóa

| Tầng | Công nghệ lựa chọn | Phiên bản | Lý do & Vai trò |
|---|---|---|---|
| **Frontend** | Next.js (App Router), React, TypeScript | Next 15, React 19 | SSR/SSG tối ưu SEO e-commerce, type-safety, tốc độ render cao |
| **UI Styling** | Tailwind CSS, shadcn/ui, Lucide Icons | v4 | Giao diện hiện đại, chuẩn responsive, dễ tùy biến |
| **Backend** | Java Spring Boot, Spring Data JPA, Actuator | Java 21, Spring Boot 3/4 | Nền tảng doanh nghiệp mạnh mẽ, quản lý transaction chặt chẽ, type-safe |
| **Database** | PostgreSQL | 16-alpine | RDBMS mạnh mẽ, hỗ trợ toàn vẹn quan hệ (ACID) cho đơn hàng & giỏ hàng |
| **Reverse Proxy** | Nginx | Alpine | Định tuyến an toàn, cân bằng tải, SSL termination, che giấu cấu trúc nội bộ |
| **Containerization**| Docker & Docker Compose | Latest | Multi-stage build, chạy non-root user (`spring:spring`), quản lý multi-container |
| **CI/CD** | GitHub Actions | Workflows v4 | Tự động hóa lint, unit test, build image và deploy qua SSH an toàn |
| **Edge & CDN** | Cloudflare | Free / Pro | Quản lý DNS, TLS Full (strict), WAF chặn tấn công, chống DDoS, bảo vệ Origin IP |

### 2.2. Hạ tầng triển khai

- **01 Ubuntu VPS** (Tối thiểu 2 vCPU, 4GB-8GB RAM).
- **01 Tên miền** cấu hình DNS proxy qua Cloudflare.
- **Môi trường cục bộ (Local):** Mô phỏng thông qua Docker Compose và file `hosts` hoặc header `Host: prostore.local`.

---

## 3. Yêu cầu ứng dụng Thương mại điện tử (Prostore)

### 3.1. Frontend (Next.js 15)

- [ ] **Giao diện người dùng:** Trang chủ hiển thị banner, danh mục, sản phẩm mới nhất và sản phẩm nổi bật (`isFeatured`).
- [ ] **Quản lý sản phẩm:** Trang danh sách sản phẩm có tìm kiếm (search by keyword), phân trang (pagination), lọc theo danh mục (category) và giá (price filter).
- [ ] **Chi tiết sản phẩm:** Hiển thị mô tả, giá, tồn kho, đánh giá (ratings/reviews), chọn số lượng mua.
- [ ] **Giỏ hàng tương tác:** Thêm vào giỏ (`Add to Cart`), tăng/giảm số lượng, xóa sản phẩm khỏi giỏ, tính tổng tiền tự động theo thời gian thực.
- [ ] **Quy trình đặt hàng (Checkout):** 4 bước chuẩn: Địa chỉ giao hàng (`Shipping`) → Phương thức thanh toán (`Payment Method`) → Xác nhận đơn hàng (`Place Order`) → Chi tiết đơn & Thanh toán (`Order Details`).
- [ ] **Xác thực & Phân quyền:**
  - Đăng nhập, đăng ký, đăng xuất, cập nhật thông tin cá nhân.
  - Phân tách giao diện rõ ràng giữa Khách hàng (`CUSTOMER`) và Quản trị viên (`ADMIN`).
- [ ] **Trải nghiệm người dùng (UX):**
  - Xử lý đầy đủ 3 trạng thái: **Loading (Skeleton), Empty State, Error Alert**.
  - Form validation chặt chẽ phía client trước khi gửi request tới API.

### 3.2. Backend (Spring Boot 3/Java 21)

- [ ] **Bảo mật & Phân quyền (RBAC):**
  - Xác thực qua JWT / Header Token / Session, mật khẩu lưu dạng băm an toàn (`BCrypt`).
  - Kiểm tra quyền nghiêm ngặt tại Backend (`@PreAuthorize` hoặc Security Filter) cho mọi thao tác ghi/sửa/xóa, không chỉ ẩn nút ở Frontend.
  - Người dùng thường chỉ được xem/sửa đơn hàng và giỏ hàng của chính mình.
- [ ] **Xử lý nghiệp vụ giỏ hàng (Cart Logic):**
  - Giỏ hàng gắn liền với người dùng (`user_id`).
  - Thêm sản phẩm: nếu đã có thì cộng dồn số lượng; kiểm tra tồn kho (`stockQuantity`) trước khi cho phép thêm.
- [ ] **Xử lý giao dịch đặt hàng (Order Transaction):**
  - Luồng tạo đơn chạy trong transaction nguyên tử (`@Transactional`): Tạo bản ghi Order & OrderItems → Trừ tồn kho sản phẩm → Dọn sạch giỏ hàng.
  - Nếu thiếu hàng hoặc có lỗi bất ngờ, toàn bộ tiến trình phải rollback tự động.
- [ ] **Quản lý chuyển đổi trạng thái đơn hàng (Order State Flow):**
  - Các trạng thái hợp lệ: `PENDING → CONFIRMED → SHIPPED → DELIVERED`.
  - Hủy đơn (`CANCELLED`) chỉ áp dụng khi đơn chưa chuyển sang trạng thái đã giao; hoàn trả lại số lượng tồn kho nếu hủy đơn.
- [ ] **Chuẩn hóa API & Xử lý lỗi:**
  - Validate toàn bộ Request Body (`@Valid`), trả mã lỗi HTTP chuẩn (400, 401, 403, 404, 409, 422).
  - Không bao giờ để lộ stacktrace Java hoặc thông tin cơ sở dữ liệu trong response.
  - Cung cấp endpoint kiểm tra tình trạng dịch vụ: `/actuator/health` (liveness & readiness).

### 3.3. Dữ liệu mẫu & Kiểm thử (Testing & Seeding)

- [ ] Seed sẵn dữ liệu giả lập chất lượng cao:
  - Tối thiểu 2 tài khoản: 01 Admin (`admin@prostore.com`), 01 Customer (`user@prostore.com`).
  - Tối thiểu 10 sản phẩm phong phú về danh mục (Electronics, Fashion, Home, v.v.), có hình ảnh, giá và tồn kho đa dạng.
  - Một số đơn hàng mẫu ở các trạng thái khác nhau.
- [ ] Bộ kịch bản kiểm thử (Test Cases):
  - Test xác thực: Đăng nhập sai pass, token hết hạn, gọi API bảo vệ khi chưa đăng nhập.
  - Test phân quyền: Customer gọi endpoint Admin (phải trả 403 Forbidden).
  - Test đặt hàng: Đặt vượt quá tồn kho (phải chặn và báo lỗi 400).
  - Test tính toàn vẹn: Sau khi đặt hàng thành công, tồn kho giảm đúng và giỏ hàng trống.

---

## 4. Cơ sở dữ liệu PostgreSQL

- [ ] **Mô hình thực thể (ERD):** Thiết kế chuẩn hóa tối thiểu 3NF, đầy đủ Khóa chính (PK), Khóa ngoại (FK), quan hệ 1-1, 1-N.
- [ ] **Từ điển dữ liệu (Data Dictionary):** Tài liệu hóa chi tiết từng bảng, tên cột, kiểu dữ liệu, ràng buộc, mô tả ý nghĩa.
- [ ] **Ràng buộc toàn vẹn:**
  - `UNIQUE` cho email người dùng.
  - `NOT NULL` cho các trường cốt lõi (tên, giá, số lượng, trạng thái).
  - Khóa ngoại có hành vi cascade/restrict phù hợp để tránh dữ liệu mồ côi.
- [ ] **Đánh chỉ mục (Indexing):** Đánh Index trên các cột tìm kiếm thường xuyên: `products(name)`, `products(category)`, `orders(user_id)`, `orders(status)`.
- [ ] **Quản lý phiên bản Migration:** Dùng script SQL có đánh version rõ ràng (`V1__init_schema.sql`, `V2__seed_data.sql`).
- [ ] **Bảo đảm lưu trữ bền vững (Data Persistence):**
  - Khai báo Docker Named Volume (`postgres_data:/var/lib/postgresql/data`).
  - Kiểm chứng: Restart/Recreate container PostgreSQL, toàn bộ dữ liệu sản phẩm và đơn hàng vẫn nguyên vẹn.
- [ ] **Sao lưu & Phục hồi:** Có script sao lưu tự động `backup.sh` (`pg_dump`) và kịch bản phục hồi `restore.sh`.

---

## 5. Kiến trúc Hạ tầng và Docker Compose

### 5.1. Mô hình luồng dữ liệu mạng

```
Người dùng / Trình duyệt
          │ HTTPS (Cổng 443)
          ▼
Cloudflare (DNS Proxy, TLS Full Strict, WAF, Rate Limiting)
          │ HTTPS (Origin CA Certificate)
          ▼
Ubuntu VPS (Firewall UFW chỉ mở 80, 443 và cổng SSH)
          │
          ▼
Nginx Reverse Proxy Container (Public: 80, 443)
   ├── /api/*   ──────► Backend Spring Boot Container (Port nội bộ 8080)
   │                           │
   │                           ▼
   │                    PostgreSQL Container (Port nội bộ 5432 - KHÔNG PUBLIC)
   └── /*       ──────► Frontend Next.js Container (Port nội bộ 3000)
```

### 5.2. Tiêu chuẩn Dockerfile & Docker Compose

- [ ] **Multi-stage Dockerfile cho Backend:**
  - Stage 1: Build với Maven (`maven:3.9.6-eclipse-temurin-21-alpine`).
  - Stage 2: Runtime siêu nhẹ (`eclipse-temurin:21-jre-alpine`).
  - **DevSecOps Non-root:** Tạo user/group riêng (`spring:spring`), lệnh `USER spring:spring`.
- [ ] **Multi-stage Dockerfile cho Frontend:**
  - Tối ưu build Next.js Standalone, giảm kích thước image dưới 200MB.
- [ ] **Thiết lập Docker Compose chuẩn hóa:**
  - Định nghĩa rõ các service: `reverse-proxy`, `frontend`, `backend`, `database`.
  - Phân tách mạng nội bộ: `frontend-net`, `backend-net`.
  - Thiết lập `healthcheck` cho database (`pg_isready`) và backend (`/actuator/health`).
  - Cấu hình `restart: unless-stopped` và giới hạn dung lượng log (`max-size: "10m"`, `max-file: "3"`).

---

## 6. Git, CI/CD và Vận hành Tự động

### 6.1. Quy trình Git & Nhánh

- [ ] Nhánh `main` là production, được bảo vệ (Branch Protection Rules).
- [ ] Tính năng mới làm trên `feature/<tên-tính-năng>`, sửa lỗi trên `fix/<tên-lỗi>`.
- [ ] Mỗi commit tuân theo chuẩn Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`).
- [ ] Mở PR vào `main`, đính kèm checklist kiểm tra và test evidence trước khi merge.

### 6.2. Pipeline GitHub Actions (CI/CD)

- [ ] **CI Pipeline (Pull Request):**
  - Chạy lint & kiểm tra cú pháp Frontend & Backend.
  - Thực thi Unit & Integration Test tự động.
  - Build thử nghiệm image Docker. Báo cáo trạng thái Pass/Fail trên PR.
- [ ] **CD Pipeline (Merge to `main`):**
  - Build image chính thức, gán thẻ (tag) bằng Commit SHA ngắn và số phiên bản (`v1.0.x`).
  - Push image lên Container Registry.
  - SSH vào VPS: cập nhật biến môi trường, pull image mới, chạy migration, restart service với downtime tối thiểu.
  - Chạy smoke test tự động kiểm tra endpoint `/actuator/health`.

### 6.3. Script vận hành trên Server

- [ ] `scripts/deploy.sh`: Script tự động hóa kéo code/image mới, backup DB, chạy compose và in log xác nhận.
- [ ] `scripts/verify.sh`: Script kiểm tra nhanh tính sẵn sàng: container status, port listening (`ss -tulpn`), phản hồi API `200 OK`.
- [ ] `scripts/rollback.sh`: Kịch bản quay ngược về image SHA trước đó khi gặp sự cố release.

---

## 7. Cloudflare và Bảo vệ An toàn Truy cập

- [ ] **Chế độ mã hóa:** Bật **SSL/TLS Full (strict)** kết hợp cài đặt chứng chỉ Cloudflare Origin CA trên Nginx.
- [ ] **Che giấu Origin IP:** VPS cấu hình Firewall (UFW) chỉ cho phép traffic HTTP/HTTPS xuất phát từ dải IP của Cloudflare. Chặn truy cập trực tiếp bằng IP VPS.
- [ ] **WAF & Security Rules:**
  - Bật bảo vệ chống DDoS, Bot Fight Mode.
  - Thiết lập Rate Limiting trên các endpoint nhạy cảm (như `/api/auth/login`).
- [ ] **Cấu hình Cache thông minh:**
  - Cache tài nguyên tĩnh của Frontend (`/_next/static/*`, hình ảnh sản phẩm).
  - **Tuyệt đối không cache:** Toàn bộ các API dynamic `/api/*` (đặc biệt là giỏ hàng, thông tin thanh toán, đơn hàng).

---

## 8. Xử lý Sự cố & Giả lập Tình huống Kỹ thuật

Bắt buộc lập tài liệu phân tích và hướng xử lý cho 5 tình huống kinh điển:

| # | Tình huống giả định | Hiện tượng thực tế | Phương án xử lý & Khắc phục |
|---|---|---|---|
| 1 | **Nginx 502 Bad Gateway** | Frontend truy cập bình thường nhưng gọi `/api/...` trả 502 | Kiểm tra `docker logs backend`, xác minh backend container còn sống không, kiểm tra tên service trong `proxy_pass` |
| 2 | **Database Connection Refused** | Backend báo lỗi `JDBCConnectionException` khi khởi động | Kiểm tra PostgreSQL container, biến môi trường `SPRING_DATASOURCE_URL`, network nội bộ giữa Backend và DB |
| 3 | **Release mới gây lỗi API Đặt hàng** | Sau khi deploy bản mới, API tạo đơn bị văng lỗi 500 | Kiểm tra release log, kích hoạt `rollback.sh` đưa hệ thống về image SHA an toàn trước đó, phân tích log để sửa code |
| 4 | **Lỗi Chứng chỉ SSL / Cloudflare 525/526** | Trình duyệt báo lỗi SSL handshake | Kiểm tra hạn chứng chỉ Origin CA trên Nginx, kiểm tra cấu hình domain và chế độ mã hóa trên Cloudflare dashboard |
| 5 | **Đơn hàng bị trừ tồn kho nhưng không tạo được Order** | Thiếu tính nguyên tử trong database | Đảm bảo bọc toàn bộ flow tạo đơn trong `@Transactional`, kiểm tra cơ chế rollback của Spring Data JPA |

---

## 9. Cấu trúc Repository chuẩn

Toàn bộ dự án phải được tổ chức ngăn nắp theo đúng cấu trúc sau:

```
D:\Du_An_Thuong_Mai_Dien_Tu\
├── frontend/                 # Ứng dụng Next.js 15 (App Router, Tailwind CSS, shadcn/ui)
│   ├── app/                  # Các route trang (Home, Products, Cart, Checkout, Admin)
│   ├── components/           # UI Components tái sử dụng
│   ├── lib/                  # Helper functions, API client
│   ├── Dockerfile            # Multi-stage build cho Frontend
│   └── package.json
├── backend/                  # Ứng dụng Java 21 Spring Boot
│   ├── src/main/java/        # Controller, Service, Repository, Model, DTO
│   ├── src/main/resources/   # application.yml, banner.txt
│   ├── Dockerfile            # Multi-stage non-root container
│   ├── pom.xml
│   ├── mvnw & mvnw.cmd
├── database/                 # Cơ sở dữ liệu
│   ├── migrations/           # Các script SQL khởi tạo và cập nhật schema (V1, V2)
│   └── seeds/                # Dữ liệu giả lập mẫu cho sản phẩm và tài khoản
├── infra/                    # Hạ tầng và cấu hình máy chủ
│   ├── nginx/                # nginx.conf, proxy_params
│   └── compose/              # docker-compose.yml, docker-compose.prod.yml, .env.example
├── scripts/                  # Kịch bản tự động hóa
│   ├── deploy.sh             # Script deploy tự động
│   ├── verify.sh             # Script kiểm tra sau deploy
│   ├── backup.sh             # Script sao lưu DB
│   └── rollback.sh           # Script hoàn nguyên phiên bản
├── docs/                     # Tài liệu kỹ thuật
│   ├── architecture/         # Sơ đồ kiến trúc hệ thống, sơ đồ mạng
│   ├── database/             # ERD diagram, Data Dictionary
│   ├── api/                  # OpenAPI/Swagger spec, Postman Collection
│   ├── incidents/            # Báo cáo xử lý 5 tình huống sự cố kỹ thuật
│   └── tong-hop.md           # Đánh giá tổng hợp toàn diện hệ thống
├── .github/workflows/        # CI/CD Workflows (ci.yml, cd.yml)
├── AI_USAGE.md               # Nhật ký sử dụng và kiểm chứng code AI
├── LEARNING_NOTES.md         # Tổng hợp bài học và kinh nghiệm sửa lỗi
├── ROADMAP.md                # Lộ trình hoàn thiện các giai đoạn
└── README.md                 # Tài liệu giới thiệu và hướng dẫn chạy hệ thống
```

---

## 10. Checklist Nghiệm thu Dự án Tổng thể

### Ứng dụng & Nghiệp vụ (P0)
- [ ] Chạy mượt mà luồng E-commerce hoàn chỉnh: Xem hàng → Tìm kiếm/Lọc → Thêm giỏ hàng → Đặt hàng → Xem chi tiết đơn.
- [ ] Đăng nhập, đăng ký, phân quyền Customer vs Admin hoạt động chuẩn xác ở Backend.
- [ ] Giao diện Next.js hiển thị đẹp mắt, không giật lag, có đầy đủ Loading/Error state.
- [ ] Endpoint `/actuator/health` phản hồi chính xác trạng thái của Service và kết nối Database.

### Cơ sở dữ liệu (P0)
- [ ] ERD và Data Dictionary hoàn chỉnh, khớp chính xác với entity code.
- [ ] Migration có version rõ ràng, nạp đầy đủ dữ liệu mẫu phong phú.
- [ ] Dữ liệu không bị mất khi restart container (kiểm chứng named volume).
- [ ] Database tuyệt đối không mở port ra môi trường bên ngoài.

### Hạ tầng, CI/CD & Bảo mật (P0 - P1)
- [ ] Docker Compose chạy trơn tru toàn bộ 4 service (`frontend`, `backend`, `database`, `reverse-proxy`).
- [ ] Backend container chạy bằng user không phải root (`USER spring:spring`).
- [ ] Nginx định tuyến chính xác: `/api` vào Backend, `/` vào Frontend.
- [ ] Pipeline CI chạy test tự động khi mở Pull Request.
- [ ] Thiết lập Cloudflare che giấu Origin IP và bật SSL Full (strict).

### Hồ sơ Bàn giao & Tài liệu (P0)
- [ ] `README.md` hướng dẫn đầy đủ cách chạy từ local đến production.
- [ ] `AI_USAGE.md` ghi nhận trung thực và minh bạch quá trình tương tác AI.
- [ ] `docs/tong-hop.md` phân tích kiến trúc, rủi ro và các giải pháp cải thiện.

---

## PHỤ LỤC A: ĐẶC TẢ CHI TIẾT HỆ THỐNG PROSTORE E-COMMERCE

### 1. Phân quyền Người dùng (Roles)
- **`CUSTOMER`**: Khách hàng đã đăng nhập. Quyền hạn: Quản lý giỏ hàng cá nhân, tạo đơn hàng mới, xem lịch sử đơn hàng của chính mình, đánh giá sản phẩm.
- **`ADMIN`**: Quản trị viên hệ thống. Quyền hạn: Toàn quyền quản lý kho hàng (thêm, sửa, xóa sản phẩm, danh mục), cập nhật trạng thái vận chuyển của mọi đơn hàng, quản lý danh sách người dùng, xem thống kê doanh thu.

### 2. Vòng đời Trạng thái Đơn hàng (Order State Flow)
```
[PENDING] (Chờ xử lý / Đặt hàng thành công)
    │
    ▼
[CONFIRMED] (Admin xác nhận đơn hàng & chuẩn bị xuất kho)
    │
    ▼
[SHIPPED] (Đã giao cho đơn vị vận chuyển)
    │
    ▼
[DELIVERED] (Đã giao hàng thành công tới khách hàng)
    │
(Đơn ở trạng thái PENDING hoặc CONFIRMED có thể chuyển sang [CANCELLED] - Hủy đơn & hoàn lại tồn kho)
```

### 3. Danh mục API Cốt lõi (Core Endpoints)

| Method | Endpoint | Quyền hạn | Mục đích nghiệp vụ |
|---|---|---|---|
| **POST** | `/api/auth/register` | Public | Đăng ký tài khoản khách hàng mới |
| **POST** | `/api/auth/login` | Public | Đăng nhập hệ thống, trả về Token/Session |
| **GET** | `/api/products` | Public | Lấy danh sách sản phẩm (hỗ trợ `page`, `size`, `keyword`, `category`) |
| **GET** | `/api/products/{id}` | Public | Lấy chi tiết thông tin sản phẩm và đánh giá |
| **GET** | `/api/cart` | Customer | Lấy danh sách sản phẩm và tổng tiền trong giỏ hàng |
| **POST** | `/api/cart` | Customer | Thêm sản phẩm vào giỏ (kiểm tra tồn kho) |
| **DELETE**| `/api/cart/{itemId}` | Customer | Xóa 1 sản phẩm khỏi giỏ hàng |
| **DELETE**| `/api/cart` | Customer | Xóa toàn bộ giỏ hàng |
| **POST** | `/api/orders` | Customer | Đặt hàng (`placeOrder`), trừ tồn kho, xóa giỏ trong 1 transaction |
| **GET** | `/api/orders/mine` | Customer | Xem danh sách đơn hàng đã mua của cá nhân |
| **GET** | `/api/orders/{id}` | Customer/Admin | Xem chi tiết thông tin đơn hàng |
| **PUT** | `/api/orders/{id}/pay` | Customer/Admin | Cập nhật trạng thái thanh toán đơn hàng |
| **PUT** | `/api/admin/orders/{id}/deliver`| Admin | Cập nhật đơn hàng thành đã giao (`DELIVERED`) |
| **POST** | `/api/admin/products` | Admin | Thêm sản phẩm mới vào kho |
| **PUT** | `/api/admin/products/{id}` | Admin | Chỉnh sửa thông tin, giá, tồn kho sản phẩm |
| **DELETE**| `/api/admin/products/{id}` | Admin | Xóa sản phẩm khỏi hệ thống |
| **GET** | `/actuator/health` | Public | Kiểm tra trạng thái hoạt động của Service & Database |

### 4. Thiết kế Thực thể Dữ liệu (Core Schema)

| Tên bảng | Các trường chính (Columns) | Ràng buộc chính (Constraints) |
|---|---|---|
| `users` | `id`, `email`, `password_hash`, `first_name`, `last_name`, `phone`, `role`, `created_at` | PK (`id`), `UNIQUE(email)`, `NOT NULL` |
| `addresses`| `id`, `user_id`, `street`, `city`, `postal_code`, `country` | PK (`id`), FK (`user_id` → `users.id`) |
| `products` | `id`, `name`, `slug`, `description`, `price`, `stock_quantity`, `category`, `image_url`, `rating`, `num_reviews`, `is_featured`, `created_at` | PK (`id`), `NOT NULL(name, price, stock_quantity)` |
| `carts` | `id`, `user_id`, `created_at`, `updated_at` | PK (`id`), FK (`user_id` → `users.id`), 1-to-1 với `users` |
| `cart_items`| `id`, `cart_id`, `product_id`, `quantity` | PK (`id`), FK (`cart_id`), FK (`product_id`), `quantity > 0` |
| `orders` | `id`, `user_id`, `shipping_address_id`, `payment_method`, `items_price`, `shipping_price`, `tax_price`, `total_price`, `is_paid`, `paid_at`, `is_delivered`, `delivered_at`, `status`, `created_at` | PK (`id`), FK (`user_id`), FK (`shipping_address_id`), `status IN ('PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED')` |
| `order_items`| `id`, `order_id`, `product_id`, `name`, `quantity`, `price`, `image_url` | PK (`id`), FK (`order_id`), FK (`product_id`) |
