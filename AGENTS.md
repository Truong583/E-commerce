# AGENTS.md — Hướng dẫn cho AI Agent & Developer (Prostore)

Tài liệu này cung cấp ngữ cảnh kiến trúc thực tế, quy ước mã nguồn, lệnh kiểm tra và các ràng buộc bắt buộc từ [PROJECT_STANDARD.md](./PROJECT_STANDARD.md) khi làm việc trong repository `D:\Du_An_Thuong_Mai_Dien_Tu`.

---

## 1. Tổng quan Dự án & Vai trò
- **Tên dự án:** `prostore` (E-Commerce Fullstack + DevSecOps).
- **Quy mô thực hiện:** Dự án do **một người** làm toàn diện (Frontend, Backend, Database, Infra, CI/CD, Bảo mật, Docs).
- **Thứ tự ưu tiên (theo `PROJECT_STANDARD.md`):**
  - **P0 (Bắt buộc):** Luồng E-commerce cốt lõi, phân quyền/bảo mật, DB persistence & cô lập port, Docker non-root, Nginx routing, tài liệu bàn giao.
  - **P1 (Chuẩn hóa):** CI/CD GitHub Actions, backup/restore script, Cloudflare WAF/SSL.
  - **P2 (Mở rộng):** Tối ưu nâng cao (cần nêu rõ trade-off khi làm).

---

## 2. Cấu trúc Repository Hiện tại vs Quy chuẩn

### Thực tế đang có trong repo
```
D:\Du_An_Thuong_Mai_Dien_Tu\
├── .agents/skills/            # Project AI skills (frontend-design, vercel-react-best-practices, gsap-*)
├── .github/workflows/ci.yml   # CI Pipeline (Gitleaks, paths-filter, FE/BE/Infra CI, Docker + Trivy, CI Gate)
├── frontend/                  # Next.js 16.4.6 (App Router, standalone), React 19.3, TS, Tailwind v4, Prisma 6.19, Dockerfile
├── backend/                   # Java 21, Spring Boot 4.1.2, JPA, Validation, Actuator, PostgreSQL, Dockerfile
├── infra/                     # Docker Compose (3 services: db, backend, frontend on 127.0.0.1) & Host Nginx vhost template
├── database/                  # SQL Migrations (V1, V3, V4) & Seeds (database/seeds/V2__seed_data.sql)
├── scripts/                   # Ops scripts đã hoàn thiện: backup.sh, restore.sh, verify.sh, deploy.sh, rollback.sh
├── docs/                      # SPEC.md, database/ERD.md, api/API_CONTRACT.md, incidents/SECURITY_AUDIT_BUOI_08.md, architecture/PERFORMANCE_BENCHMARK_BUOI_09.md
├── PROJECT_STANDARD.md        # Bộ quy chuẩn bắt buộc toàn dự án
├── README.md                  # Giới thiệu tổng quan
├── ROADMAP.md                 # Lộ trình tham khảo backend/microservices
├── AI_USAGE.md                # Nhật ký sử dụng & kiểm chứng AI
└── LEARNING_NOTES.md          # Ghi chú bài học & fix lỗi
```

> **Lưu ý các thành phần đã hoàn thiện so với bản kế hoạch ban đầu:** `scripts/` (`backup.sh`, `restore.sh`, `verify.sh`, `deploy.sh`, `rollback.sh`), `docs/incidents/SECURITY_AUDIT_BUOI_08.md`, `docs/architecture/PERFORMANCE_BENCHMARK_BUOI_09.md`, và `database/migrations/V1..V4` đã có đầy đủ nội dung và đã kiểm chứng. Phần chưa tạo riêng chỉ còn `.github/workflows/cd.yml` (hiện triển khai Production qua `scripts/deploy.sh` & `scripts/rollback.sh`).

---

## 3. Lưu ý Kiến trúc & Điểm Cần Cẩn Trọng (Rất Quan Trọng)

Hiện tại **Frontend** và **Backend** đang tồn tại song song với **hai mô hình dữ liệu khác nhau** trên cùng database PostgreSQL (`pdt` ở `localhost:5432`):

1. **Frontend (`frontend/`) hiện đang kết nối DB trực tiếp qua Prisma:**
   - Dùng `prisma/schema.prisma` và `db/prisma.ts` (extended client có kiểu chặt) với khóa chính **UUID** (`@db.Uuid`), tên model PascalCase (`Product`, `User`, `Order`, `OrderItem`, `Review`, `Cart`, `Account`, `Session`, `VerificationToken`).
   - Toàn bộ nghiệp vụ nằm trong Next.js Server Actions (`lib/actions/*.actions.ts`), xác thực bằng NextAuth v5 (`auth.ts`, `types/next-auth.d.ts`, `bcrypt-ts-edge`, JWT strategy) và phân quyền tập trung qua `lib/auth-guard.ts` (`requireAuth`, `requireCurrentUser`, `requireAdmin`).
   - Middleware (`middleware.ts`) quản lý cookie `sessionCartId` (`httpOnly`, `sameSite: lax`, `secure` trên prod) và bảo vệ route (`/shipping-address`, `/payment-method`, `/place-order`, `/profile`, `/user`, `/order`, `/admin`).
2. **Backend (`backend/`) là Spring Boot REST API độc lập (đã chuẩn hóa theo `V1__init_schema.sql`):**
   - Dùng Spring Data JPA với khóa chính **`Long` (`BIGSERIAL`)**, khớp schema SQL `V1..V4` (`roles`, `users`, `user_sessions`, `audit_logs`, `addresses`, `categories`, `products`, `carts`, `cart_items`, `orders`, `order_items`, `payment_events`).
   - Đã hoàn thiện đầy đủ: JWT Auth (`/api/auth/{register,login,refresh,logout}` + SHA-256 refresh session rotation + `HttpOnly; SameSite=Lax` cookie), `AuthRateLimiter` (`429`), `@PreAuthorize` RBAC (`CUSTOMER`/`ADMIN`), Anti-IDOR `OwnershipGuard`, Catalog/Cart/Order/Webhook HMAC-SHA256 Idempotent (`FOR UPDATE` + atomic stock + `OrderStateMachine`), 3 báo cáo SQL Aggregation + CSV RFC-4180 (`/api/admin/reports/*`), Upload ảnh kiểm tra magic bytes (`/api/admin/uploads/images`, `/api/uploads/{fileName}`), `AuditLogService` (`REQUIRES_NEW` cho `LOGIN_FAILED`/`LOGIN_RATE_LIMITED`), Security Headers (`CSP`, `Permissions-Policy`, `X-Frame-Options`, `Referrer-Policy`), và bộ **28 integration tests**.
   - Đã có `application-prod.yaml` (`ddl-auto: validate`, chỉ expose `/actuator/health`, tắt `shutdown`, `APP_UPLOAD_DIR=/tmp/uploads`), `@Valid` Bean Validation, `GlobalExceptionHandler` (`ApiErrorResponse` chuẩn hóa 400/401/403/404/409/413/422/429/500 không lộ stacktrace).

**Quy tắc cho Agent:**
- Khi thao tác DB (`prisma db push`, `prisma migrate`, hoặc chạy Spring Boot `ddl-auto: update`), **luôn kiểm tra xem thay đổi có ảnh hưởng đến schema còn lại hay không**.
- Khi được yêu cầu tích hợp Frontend gọi Backend API (hoặc đi qua Nginx `/api/*`), cần thống nhất rõ hợp đồng DTO/ID (`UUID` vs `Long`) và cơ chế Auth (NextAuth vs JWT Backend) trước khi sửa hàng loạt.

---

## 4. Hướng dẫn Làm việc với Frontend (`frontend/`)

### Stack & Phiên bản thực tế
- **Next.js `16.4.6`** (App Router, Turbopack), **React `19.3.0`**, **TypeScript `^5` (`strict: true`)**.
- **Tailwind CSS v4** (`@tailwindcss/turbopack`), **shadcn** (`components/ui/*`), **Lucide React**.
- **Prisma `6.19.3`**, **Zod `4.6.7`**, **React Hook Form `7.92.0`**, **NextAuth `5.0.0-beta.32`**.
- **Thanh toán & Biểu đồ:** `stripe`, `@stripe/react-stripe-js`, `recharts`.

### Quy ước bắt buộc
- **Đọc docs Next.js 16 cục bộ:** Next.js 16 có breaking changes so với các phiên bản cũ (ví dụ `params` là `Promise`, quy ước middleware/proxy). Khi không chắc chắn API, hãy tra cứu trong `frontend/node_modules/next/dist/docs/`.
- **TypeScript strict & Auth Guard:** Mọi hàm/callback phải có kiểu rõ ràng (không dùng `any`), giữ nguyên alias `@/*`, tận dụng `types/next-auth.d.ts` và `lib/auth-guard.ts` (`requireAuth`, `requireCurrentUser`, `requireAdmin`) cho mọi trang/Server Action bảo vệ. Sau khi chỉnh sửa, **bắt buộc** chạy `npx tsc --noEmit` và `npm run lint` không lỗi.
- **Validation & Error Masking:** Validate dữ liệu bằng Zod v4 schema trong `lib/validator.ts`; giữ hằng số trong `lib/constants/index.ts`; dùng `formatError` (hỗ trợ Zod v4 `issues` + mask lỗi Prisma) và `getSafeCallbackUrl` (chống Open Redirect) trong `lib/utils.ts`.
- **Shared & UI Components:** Tái sử dụng các component dùng chung trong `components/shared/` (`dashboard-layout`, `dashboard-nav`, `order-items-table`, `order-summary-card`, `checkout-steps`, `delete-dialog`, `pagination`, `product/`, `header/`) và UI primitives trong `components/ui/` trước khi tạo mới.
- **UX States:** Đảm bảo xử lý đầy đủ **Loading** (`loading.tsx` / `useTransition` / Skeleton), **Empty State**, và **Error / Toast** (`hooks/use-toast.ts`).
- **Biến môi trường:** Không hardcode secret; cập nhật `frontend/.env.example` khi thêm biến môi trường mới (không đưa giá trị thật vào `.env.example`).

### Lệnh thường dùng (`cd frontend`)
```bash
npm run dev              # Chạy dev server (http://localhost:3000)
npx tsc --noEmit         # Kiểm tra lỗi TypeScript (bắt buộc pass trước khi kết thúc)
npm run lint             # Chạy ESLint
npm run build            # Kiểm tra build production
npx prisma generate      # Tạo lại Prisma Client sau khi sửa schema.prisma
npx prisma db push       # Đồng bộ schema xuống DB local
npx tsx ./db/seed.ts     # Nạp dữ liệu mẫu vào DB
```

---

## 5. Hướng dẫn Làm việc với Backend (`backend/`)

### Stack & Cấu trúc thực tế
- **Java 21**, **Spring Boot `4.1.2`** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`, `postgresql`, `lombok`).
- Cấu trúc package dưới `com.myapp.myapp`:
  - `controller/` (`ProductController`, `UserController`, `CartController`, `OrderController`)
  - `service/` (`ProductService`, `UserService`, `CartService`, `OrderService`)
  - `mapper/` (`ProductMapper`, `UserMapper`, `CartMapper`, `OrderMapper`)
  - `repository/` (Spring Data JPA Repositories; `CartRepository` trả `Optional<Cart>`)
  - `model/` (JPA Entities dùng `@Entity` + `@Table` + `@Getter`/`@Setter` & Enums: `Product`, `User`, `UserRole`, `Address`, `Cart`, `CartItem`, `Order`, `OrderItem`, `OrderStatus`)
  - `dto/` (Request/Response DTOs có Jakarta Validation: `ProductRequest`, `ProductResponse`, `UserUpsertRequest`, `UserResponse`, `AddressDTO`, `AddCartRequest`, `CartResponse`, `CartItemResponse`, `OrderResponse`, `OrderItemResponse`)
  - `exception/` (`GlobalExceptionHandler`, `ApiErrorResponse`, `ResourceNotFoundException`, `BadRequestException`, `ForbiddenException`)
- **Dockerfile:** Multi-stage build (`maven:3.9.6-eclipse-temurin-21-alpine` -> `eclipse-temurin:21-jre-alpine`, copy `target/*.jar`), chạy với non-root user `spring:spring`, expose port `8080`.

### Quy ước bắt buộc
- **Atomic Transactions:** Các thao tác thay đổi nhiều bảng (như đặt hàng: tạo `Order`/`OrderItem` -> kiểm tra & trừ `stockQuantity` -> xóa `CartItem`) **phải** nằm trong `@Transactional` (xem mẫu `OrderService.placeOrder`).
- **Không lộ thông tin nội bộ:** Không trả stacktrace Java hoặc chi tiết SQL/DB ra response HTTP; chuẩn hóa thông điệp lỗi qua DTO/ExceptionHandler.
- **Bảo mật & Phân quyền:** Khi triển khai auth/RBAC theo `PROJECT_STANDARD.md`, mật khẩu phải băm bằng BCrypt, kiểm tra quyền ở tầng Backend (không chỉ dựa vào header `X-USER-ID` hoặc ẩn nút ở FE), đảm bảo user chỉ truy cập được giỏ hàng/đơn hàng của chính mình.
- **Docker Non-Root:** Giữ nguyên cơ chế chạy `USER spring:spring` trong `backend/Dockerfile`.
- **Healthcheck:** Đảm bảo `/actuator/health` hoạt động ổn định phục vụ Docker/CI smoke test.

### Lệnh thường dùng (`cd backend`)
```bash
# Windows PowerShell / CMD
.\mvnw.cmd test             # Chạy unit/integration test
.\mvnw.cmd clean package    # Build file JAR
.\mvnw.cmd spring-boot:run  # Chạy server tại http://localhost:8080
```

---

## 6. Security & Ops Guardrails (DevSecOps & Self-Service)

Dự án hướng tới vận hành chuẩn **DevSecOps** và **Self-Service** (tự động hóa, lặp lại an toàn, giảm thao tác thủ công). AI Agent và Developer bắt buộc tuân thủ các hàng rào bảo vệ sau:

### 6.1. Security Guardrails (AppSec, Secrets, Container & Network)
1. **Secrets & Environment Hygiene:**
   - Tuyệt đối không hardcode hoặc commit `.env`, DB password, JWT secret, API keys (`Stripe`, `PayPal`, `Resend`, `Uploadthing`), hoặc Origin CA private key vào Git.
   - Mọi biến môi trường mới phải được khai báo mẫu an toàn trong `.env.example`. Lưu ý `backend/src/main/resources/application.yaml` hiện có giá trị mặc định local (`password: 123`) — **bắt buộc** override qua env var trên staging/production.
2. **Container Hardening (Non-Root & Minimal Image):**
   - Tất cả `Dockerfile` (`backend/Dockerfile`, `frontend/Dockerfile`) phải dùng **multi-stage build**, giữ image gọn nhẹ (Next.js `standalone`, Java `jre-alpine`), có `.dockerignore` loại bỏ `.env`, `.git`, `node_modules`, `target`.
   - **Bắt buộc chạy non-root:** Backend giữ `USER spring:spring`, Frontend tạo và chạy dưới user non-root riêng.
3. **Database & Network Isolation:**
   - PostgreSQL (`5432`) chỉ giao tiếp trong mạng nội bộ Docker (`backend-net`); **tuyệt đối không publish port `5432` ra ngoài Internet** trên Compose/VPS.
   - Tách `frontend-net` và `backend-net`: Docker Compose chạy 3 service (`database`, `backend`, `frontend`) trong đó `backend` và `frontend` chỉ bind loopback nội bộ (`127.0.0.1:8080` và `127.0.0.1:3000`). Nginx chạy chung trên Ubuntu VPS host định tuyến `/api/*` → `127.0.0.1:8080` và `/*` → `127.0.0.1:3000` (theo mẫu `infra/nginx/nginx.prod.conf.template`).
4. **Edge, WAF & Transport Security (Cloudflare + Nginx + UFW):**
   - Bật **Cloudflare SSL/TLS Full (strict)** kết hợp Cloudflare Origin CA trên Nginx.
   - Firewall VPS (UFW) chỉ mở SSH và HTTP/HTTPS từ dải IP Cloudflare, **chặn truy cập trực tiếp qua IP VPS**.
   - **Tuyệt đối không cache `/api/*`** (auth, cart, order, payment webhooks) tại CDN/Nginx; chỉ cache tài nguyên tĩnh (`/_next/static/*`, assets). Áp dụng Rate Limiting trên `/api/auth/*`.
5. **Application & Actuator Hardening:**
   - **RBAC thực chất ở Backend:** Mọi API ghi/xóa/admin phải xác thực JWT/Session và kiểm tra quyền ở server (`@PreAuthorize` + ownership check theo user từ token), **không tin cậy header giả mạo** (`X-USER-ID`) khi triển khai production.
   - **Khóa Actuator nhạy cảm:** `application.yaml` hiện mở `exposure.include: "*"` và `shutdown.enabled: true` phục vụ debug local. Khi lên production, **chỉ expose `/actuator/health`** (và block `/actuator/**` còn lại ở Nginx).
   - **Validate & Error Masking:** Validate mọi đầu vào (`Zod` ở FE, `@Valid` ở BE); không trả Java stacktrace hoặc chi tiết SQL ra HTTP response.

### 6.2. Ops & Self-Service Guardrails (Automation, Persistence & Recovery)
1. **Everything-as-Code (Cấm sửa tay trên Server):**
   - Không SSH vào VPS để sửa code, sửa `nginx.conf` hay `docker-compose.yml` trực tiếp. Mọi thay đổi phải đi qua Git branch → PR → CI/CD.
2. **Self-Service Scripts (`scripts/` — Idempotent & Reproducible):**
   - Mọi thao tác vận hành phải chuẩn hóa thành script tự phục vụ chạy lặp lại an toàn:
     - `scripts/deploy.sh`: Backup DB trước khi nâng cấp → pull image gắn tag Commit SHA / semver (`v1.0.x`, không phụ thuộc mù quáng `:latest`) → chạy migration → `docker compose up -d` → kiểm tra health.
     - `scripts/verify.sh`: Tự động kiểm tra trạng thái container, port listening (`ss -tulpn`), và smoke test `200 OK` (`/actuator/health`, frontend).
     - `scripts/backup.sh` & `restore.sh`: Sao lưu tự động PostgreSQL bằng `pg_dump` theo timestamp và có quy trình kiểm thử restore định kỳ.
     - `scripts/rollback.sh`: Hoàn nguyên nhanh về image Commit SHA an toàn trước đó khi phát hiện lỗi sau release (500/502).
3. **Database Persistence & Safe Schema Management:**
   - Luôn dùng Docker Named Volume (`postgres_data:/var/lib/postgresql/data`); **tuyệt đối không chạy `docker compose down -v`** hoặc xóa volume chứa dữ liệu thật. Mọi bài test dùng seed data.
   - Trên production, **không dùng `spring.jpa.hibernate.ddl-auto: update`** (chuyển sang `validate`/`none`) và quản lý thay đổi schema bằng SQL migration có version (`database/migrations/V1__...sql`).
4. **Healthcheck, Restart Policy & Log Rotation:**
   - Mọi service trong Docker Compose phải có `healthcheck` (`pg_isready` cho Postgres, `/actuator/health` cho Backend), `restart: unless-stopped`, và cấu hình xoay vòng log (`max-size: "10m"`, `max-file: "3"`) để chống tràn ổ đĩa.
5. **CI/CD Quality Gates:**
   - Pipeline CI (`.github/workflows/ci.yml`, kích hoạt khi `push`/`pull_request` vào `main`) chạy: `secret-scan` (Gitleaks `fetch-depth: 0` luôn chạy), `dorny/paths-filter` bỏ qua job nặng khi chỉ sửa `.md`, `frontend-ci` (`tsc`, `lint`, `build`), `backend-ci` (Postgres 16 + `./mvnw -B test`), `infra-validate` (`docker compose config`), `docker-frontend`/`docker-backend` (build + Trivy scan `CRITICAL,HIGH`), và `ci-gate` tổng hợp cho Branch Protection.

---

## 7. Quy trình Git & Kiểm chứng Bắt buộc (P0)

1. **Quy trình Git (khi làm việc với remote/PR):** Không push trực tiếp lên `main`; làm trên nhánh `feature/<tên>` hoặc `fix/<tên>` với commit dạng Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`).
2. **Nguyên tắc kiểm chứng (Verification):**
   - Chỉ báo hoàn thành khi đã chạy kiểm tra thực tế sau lần sửa cuối cùng (`npx tsc --noEmit`, `npm run lint`/`build`, `.\mvnw.cmd test`, `docker compose config`, hoặc curl/log thực tế).
   - Không bịa đặt đường dẫn file, tên symbol hay kết quả test chưa từng chạy.
3. **Định dạng Báo cáo Nghiệm thu (Bắt buộc ngắn gọn):**
   - Không viết báo cáo dài dòng. Mọi phản hồi hoàn thành task phải kết thúc bằng khung tối đa 10 dòng gồm:
     1. **Thay đổi chính:** (tối đa 3 gạch đầu dòng).
     2. **Kết quả chạy lệnh:** (chỉ ghi tên lệnh + PASS/FAIL).
     3. **Tự kiểm tra rủi ro (Trả lời Có/Không + tối đa 1 câu):**
        - Có vi phạm/lách luật nào trong `AGENTS.md` không?
        - Có bước test nào bị bỏ qua hoặc chưa chạy thật không?
        - Rủi ro lớn nhất nếu chạy trên Production là gì?

---

## 8. Chế độ Vừa làm vừa học (Mentor Mode — Intern Friendly)
- **Đi từng bước 1, ngắn gọn:** Khi đưa kế hoạch hoặc cần người dùng chốt quyết định, tránh hỏi dồn nhiều câu phức tạp cùng lúc; ưu tiên giải thích ngắn bằng ví dụ đời thường để Intern hiểu bản chất và tự làm lại được.
- **Nêu rõ lý do & đánh đổi:** Với thay đổi quan trọng về kiến trúc/code, kèm 1–2 dòng ngắn *"Tại sao làm cách này?"* hoặc *"Chọn A được gì / mất gì vs Chọn B"*.
- **Vẫn giữ kỷ luật báo cáo:** Mọi phản hồi hoàn thành công việc vẫn kết thúc đúng khung Báo cáo Nghiệm thu tại mục 7.3.

