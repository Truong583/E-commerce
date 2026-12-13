# PROSTORE — Fullstack E-Commerce & Curated Affiliate Platform (DevSecOps)

Hệ thống Thương mại điện tử Hybrid (**Direct Checkout** + **Curated Affiliate Drops**) được xây dựng theo chuẩn kiến trúc doanh nghiệp và DevSecOps:

- **Frontend:** Next.js `16.4.6` (App Router, Turbopack, `standalone`), React `19.3`, TypeScript (`strict: true`), Tailwind CSS v4, shadcn/ui, GSAP + Lenis, Prisma `6.19.3`, NextAuth v5.
- **Backend:** Java `21`, Spring Boot `4.1.2`, Spring Security (JWT + SHA-256 Refresh Token Rotation + RBAC + Rate Limiting), Spring Data JPA (`@EntityGraph`, `@BatchSize`, ConcurrentMapCache), Validation, Actuator, PostgreSQL `16`.
- **Database & Migrations:** PostgreSQL `16` với versioned SQL migrations ([V1](database/migrations/V1__init_schema.sql) → [V4](database/migrations/V4__buoi9_performance_indexes.sql)) và seed data ([V2__seed_data.sql](database/seeds/V2__seed_data.sql)).
- **Infra, Security & CI/CD:** Docker multi-stage non-root containers (`read_only: true`, `cap_drop: [ALL]`), network isolation (`backend-net` internal, Postgres `5432` không mở ra ngoài), Nginx Reverse Proxy + Cloudflare Origin CA, GitHub Actions CI (Gitleaks, Typecheck/Lint/Build, Maven + Postgres 16 integration tests, Trivy scan `CRITICAL,HIGH`).

---

## 1. Cấu trúc Repository

```text
├── .github/workflows/ci.yml        # CI Pipeline (Gitleaks, FE, BE, Compose, Trivy, CI Gate)
├── frontend/                       # Next.js 16 Storefront & Admin UI
├── backend/                        # Spring Boot 4 REST API (28 integration tests)
├── database/
│   ├── migrations/
│   │   ├── V1__init_schema.sql     # Core schema, DECIMAL(12,2), CHECK constraints, indexes
│   │   ├── V3__buoi6_concurrency_and_idempotency.sql  # payment_events (UNIQUE event_id)
│   │   └── V4__buoi9_performance_indexes.sql          # Composite indexes (5,000+ rows)
│   └── seeds/V2__seed_data.sql     # Dữ liệu mẫu (roles, categories, 10 products)
├── infra/
│   ├── compose/                    # docker-compose.yml, docker-compose.prod.yml, .env.example
│   └── nginx/                      # Host Nginx SSL + Rate-limit + Security Headers template
├── scripts/                        # Ops scripts: backup.sh, restore.sh, verify.sh, deploy.sh, rollback.sh
└── docs/
    ├── SPEC.md                     # Đặc tả yêu cầu chức năng & phi chức năng
    ├── api/API_CONTRACT.md         # Hợp đồng REST API & mã lỗi chuẩn
    ├── database/ERD.md             # Sơ đồ thực thể & thiết kế dữ liệu
    ├── incidents/SECURITY_AUDIT_BUOI_08.md         # Kiểm toán 12 rủi ro bảo mật
    └── architecture/PERFORMANCE_BENCHMARK_BUOI_09.md # Benchmark 5,500+ rows & EXPLAIN ANALYZE
```

---

## 2. Biến Môi trường (`.env.example`)

Không bao giờ commit file `.env` thật vào Git. Tham khảo đầy đủ biến môi trường tại:
- Hạ tầng & Production Compose: [infra/compose/.env.example](infra/compose/.env.example)
- Frontend local: [frontend/.env.example](frontend/.env.example)

| Nhóm | Biến bắt buộc trên Staging/Production | Mô tả |
| :--- | :--- | :--- |
| **PostgreSQL** | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Tên DB và tài khoản DB trong `backend-net` nội bộ |
| **Backend Auth & Security** | `JWT_SECRET`, `PAYMENT_WEBHOOK_SECRET`, `AUTH_RATE_LIMIT_MAX_ATTEMPTS`, `AUTH_RATE_LIMIT_WINDOW_SECONDS` | Khóa ký JWT HS256 (`>= 32 bytes`), khóa HMAC-SHA256 webhook và cấu hình chặn brute-force (`429`) |
| **Backend Storage & JPA** | `SPRING_PROFILES_ACTIVE=prod`, `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`, `APP_UPLOAD_DIR=/tmp/uploads`, `APP_MAX_IMAGE_BYTES=5242880` | Bắt buộc `validate` trên prod; lưu ảnh kiểm tra magic bytes ngoài classpath |
| **Frontend & NextAuth** | `DATABASE_URL`, `NEXTAUTH_SECRET`, `NEXTAUTH_URL`, `NEXT_PUBLIC_SERVER_URL`, `AUTH_TRUST_HOST` | Cấu hình phiên NextAuth v5 và domain SEO (`robots.txt` / `sitemap.xml`) |

---

## 3. Dựng chạy từ Máy sạch (Clean Machine Setup — `< 15 phút`)

### Điều kiện tiên quyết
- Docker & Docker Compose v2 (hoặc PostgreSQL 16)
- Java `21` (JDK) & Node.js `20/22`

### Cách 1: Dựng full-stack qua Docker Compose (Khuyên dùng)
```bash
# 1. Clone repo & tạo file môi trường từ mẫu
git clone <REPO_URL> prostore && cd prostore
cp infra/compose/.env.example infra/compose/.env
# (Cập nhật POSTGRES_PASSWORD, JWT_SECRET, PAYMENT_WEBHOOK_SECRET, NEXTAUTH_SECRET trong infra/compose/.env)

# 2. Validate cấu hình Compose
docker compose --env-file infra/compose/.env -f infra/compose/docker-compose.yml config -q

# 3. Khởi động database & nạp SQL migrations + seed theo thứ tự V1 -> V4
docker compose --env-file infra/compose/.env -f infra/compose/docker-compose.yml up -d database
docker exec -i prostore-db psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 < database/migrations/V1__init_schema.sql
docker exec -i prostore-db psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 < database/seeds/V2__seed_data.sql
docker exec -i prostore-db psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 < database/migrations/V3__buoi6_concurrency_and_idempotency.sql
docker exec -i prostore-db psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 < database/migrations/V4__buoi9_performance_indexes.sql

# 4. Build & chạy toàn bộ 3 service (db, backend, frontend)
docker compose --env-file infra/compose/.env -f infra/compose/docker-compose.yml up -d --build
```

### Cách 2: Chạy & Test Local nhanh (Dev / CI Parity)
```bash
# Backend (từ thư mục backend/, trỏ tới Postgres 16 đã nạp V1..V4)
./mvnw -B test        # Linux/macOS
.\mvnw.cmd test       # Windows PowerShell (28 integration tests)

# Frontend (từ thư mục frontend/)
cp .env.example .env
npm ci
npx tsc --noEmit && npm run lint && npm run build
```

---

## 4. Quy trình Sao lưu, Phục hồi & Triển khai (`scripts/`)

| Script | Mục đích | Lệnh chạy |
| :--- | :--- | :--- |
| [backup.sh](scripts/backup.sh) | Sao lưu nóng Postgres ra `.sql.gz` theo timestamp UTC và dọn bản cũ | `./scripts/backup.sh ./backups` |
| [restore.sh](scripts/restore.sh) | Khôi phục file `.sql`/`.sql.gz` sang DB mục tiêu và kiểm đếm dữ liệu | `./scripts/restore.sh ./backups/file.sql.gz prostore_restore_test` |
| [verify.sh](scripts/verify.sh) | Kiểm tra container running + `200 OK` (`/actuator/health`, `/api/health`) | `./scripts/verify.sh` |
| [deploy.sh](scripts/deploy.sh) | Backup DB → pull image tag SHA → chạy migration → `up -d` → verify | `IMAGE_TAG=<sha> ./scripts/deploy.sh` |
| [rollback.sh](scripts/rollback.sh) | Hoàn nguyên nhanh về image tag an toàn trước đó + verify | `./scripts/rollback.sh <prev_sha>` |

---

## 5. Điểm nhấn Bảo mật & Hiệu năng đã Kiểm chứng
- **Bảo mật 12 lớp ([SECURITY_AUDIT_BUOI_08.md](docs/incidents/SECURITY_AUDIT_BUOI_08.md)):** BCrypt cost 10, JWT + SHA-256 refresh session revocation, RBAC + Anti-IDOR `OwnershipGuard`, Magic-bytes image upload validation (`5MB`, UUID), `AuthRateLimiter` (`429 Too Many Requests`), Security Headers (`CSP`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`), Gitleaks & Trivy CI gates.
- **Đồng thời & Bất biến:** Atomic stock update (`WHERE stock_quantity >= qty`), `PESSIMISTIC_WRITE` row locks, `OrderStateMachine` (`422`), và Webhook HMAC-SHA256 Idempotent (`UNIQUE event_id`) — kiểm chứng bằng 50 luồng song song.
- **Hiệu năng 5.500+ bản ghi ([PERFORMANCE_BENCHMARK_BUOI_09.md](docs/architecture/PERFORMANCE_BENCHMARK_BUOI_09.md)):** Diệt N+1 (`@EntityGraph`, `@BatchSize`, 1-query category counts), `@Cacheable("categories")`, và composite indexes V4 giúp truy vấn phân trang giá tăng tốc **4.3×** và tổng hợp doanh thu tăng tốc **2.1×**.
