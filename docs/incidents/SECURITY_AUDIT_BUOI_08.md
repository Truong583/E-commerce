# Security Audit Report — Buổi 08 (12 Nhóm Rủi ro Bắt buộc)

Ngày rà soát: 2026-12-13  
Phạm vi: Toàn bộ `backend/` (Spring Boot 4.1.2 / Java 21), `frontend/` (Next.js 16.4.6 / Prisma 6.19.3), `database/`, `infra/`, `.github/workflows/ci.yml`.

## 1. Bảng Rà soát & Khắc phục 12 Nhóm Rủi ro

| # | Nhóm Rủi ro | Điểm kiểm tra & File liên quan | Kết quả Audit | Hành động Gia cường |
| :---: | :--- | :--- | :---: | :--- |
| 1 | **SQL Injection** | Backend Spring Data JPA (`@Query` với `:param`, JPA `Specification`), Frontend Prisma (`$queryRaw` template literal cố định tại `frontend/lib/actions/order.actions.ts:221`). Không có ghép chuỗi SQL từ input. | **PASS** | Giữ nguyên tham số hóa 100%, bổ sung test payload SQLi (`' OR '1'='1' --`) trong `SecurityHardeningAndEdgeCaseIntegrationTest`. |
| 2 | **XSS (Cross-Site Scripting)** | Quét toàn repo `dangerouslySetInnerHTML`, `eval(` → `0` kết quả; React auto-escape toàn bộ đầu ra; CSV Export chống công thức (`CsvExportUtil.java`). | **PASS** | Bổ sung `Content-Security-Policy` tại Backend (`SecurityConfig.java`), Next.js (`next.config.ts`) và Nginx (`nginx.prod.conf.template`). |
| 3 | **CSRF & Open Redirect** | Backend dùng JWT Stateless Bearer (`HttpOnly; SameSite=Lax; Secure` cho refresh cookie tại `AuthController.java`); Frontend dùng `getSafeCallbackUrl()` (`frontend/lib/utils.ts`) chặn redirect ngoài domain. | **PASS** | Giữ nguyên token stateless + strict SameSite/Origin redirect guard; Next.js Server Actions tự kiểm tra Origin/Host. |
| 4 | **IDOR (Truy cập chéo đối tượng)** | `OwnershipGuard.requireOwnerOrAdmin(...)` áp dụng tại `AddressService.java`, `OrderService.java`, `AuthService.java`; mọi endpoint `/api/addresses/{id}`, `/api/orders/{orderId}` kiểm tra chủ sở hữu tại Backend. | **PASS** | Đã kiểm chứng cross-user access (`403 Forbidden`) trong `SecurityAndAuthIntegrationTest` & `CoreBusinessFlowIntegrationTest`. |
| 5 | **Broken Access Control (RBAC)** | `SecurityConfig.java` + `@PreAuthorize("hasRole('ADMIN')")` bảo vệ `/api/admin/**` (`products`, `orders`, `users`, `reports`, `uploads`, `audit-logs`); Frontend dùng `requireAuth`/`requireAdmin` (`lib/auth-guard.ts`). | **PASS** | Không tin cậy header giả mạo; đã test `CUSTOMER` gọi admin APIs trả `403`. |
| 6 | **Lưu mật khẩu an toàn** | Backend dùng `BCryptPasswordEncoder(10)` (`SecurityConfig.java`); Frontend dùng `bcrypt-ts-edge` (`auth.ts`). Cột `password_hash` luôn lưu chuỗi băm `$2...`. | **PASS** | Không trả `passwordHash` trong mọi DTO (`UserResponse`, `AuthUserResponse`). |
| 7 | **Quản lý phiên (Session/JWT)** | Access Token TTL ngắn (`900s`), Refresh Token (`604800s`) băm SHA-256 lưu bảng `user_sessions` có `revoked_at` & rotate mỗi lần refresh; cookie `HttpOnly`, `SameSite=Lax`, `Secure` trên prod. | **PASS** | Refresh token cũ bị thu hồi ngay sau rotation/logout; reuse trả `401`. |
| 8 | **Upload tệp an toàn** | `FileUploadService.java` kiểm tra **magic bytes thực** (PNG/JPEG/WebP), giới hạn `5MB`, đổi tên UUID, lưu ngoài classpath (`APP_UPLOAD_DIR`), chặn path traversal, trả `X-Content-Type-Options: nosniff`. | **PASS** | Đã test file `.js`/`.exe` đổi đuôi `.png` bị chặn `400`; ảnh quá tải trả `413`. |
| 9 | **Rò rỉ thông tin qua lỗi** | `GlobalExceptionHandler.java` ẩn toàn bộ Java stacktrace & chi tiết SQL; `application-prod.yaml` bật `ddl-auto: validate`, `show-sql: false`, chỉ mở `/actuator/health` (`show-details: never`, `shutdown: false`). | **PASS** | Nginx khóa `/actuator/**` (ngoại trừ `/actuator/health`) với `403`. |
| 10 | **Chống dò mật khẩu (Rate Limiting)** | Nginx đã có `limit_req_zone ... zone=auth_limit:10m rate=10r/m` trên `/api/auth/`; tầng ứng dụng **chưa có** rate limiter riêng nếu bypass Nginx hoặc test trực tiếp Backend. | **ĐÃ VÁ** | Thêm `AuthRateLimiter.java` + `RateLimitProperties.java` + `TooManyRequestsException` (`429 Too Many Requests` + `Retry-After` + audit log `LOGIN_RATE_LIMITED`) khi sai `>= 5` lần / `60s`. |
| 11 | **Lộ bí mật & Lịch sử Git** | Quét bằng Gitleaks (`fetch-depth: 0`) trên CI; `.gitignore` & `.dockerignore` loại `.env`, `*.key`, `*.pem`; thêm đầy đủ biến mới vào `infra/compose/.env.example`. | **PASS** | Không có secret thật trong Git; `application-prod.yaml` ép đọc env var bắt buộc. |
| 12 | **Security Headers & Container** | Container Frontend/Backend chạy non-root, `read_only: true`, `cap_drop: [ALL]`, `no-new-privileges: true`; Trivy scan `CRITICAL,HIGH`. Tuy nhiên `SecurityConfig` & `next.config.ts` thiếu `CSP`/`Permissions-Policy` trực tiếp ở app layer. | **ĐÃ VÁ** | Bổ sung đủ `CSP`, `Permissions-Policy`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy` đồng bộ tại Backend, Next.js và Nginx template. |

## 2. Kiểm chứng sau gia cường
- Automated test suite (`SecurityHardeningAndEdgeCaseIntegrationTest`): kiểm chứng SQLi payload, XSS + 5 Security Headers, và Auth Brute-Force Rate Limit (`5 × 401` → lần 6 trả `429` + header `Retry-After` + bản ghi `LOGIN_RATE_LIMITED` trong `audit_logs`).
- CI pipeline (`.github/workflows/ci.yml`): Gitleaks (`fetch-depth: 0`) + Trivy (`CRITICAL,HIGH`) trên cả image Frontend & Backend.

