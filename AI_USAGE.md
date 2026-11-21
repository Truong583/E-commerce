# NHẬT KÝ SỬ DỤNG AI (AI USAGE LOG)

Theo quy định tại Mục 10 của `PROJECT_STANDARD.md`:
Mọi tương tác quan trọng, đề xuất kỹ thuật và code từ AI phải được ghi nhận, kiểm chứng và giải thích lý do.

---

## 1. Giai đoạn Backend (Spring Boot Core + Monolith APIs)
- **Mục tiêu**: Xây dựng các tính năng CRUD Users, Products, Giỏ hàng (Cart) và Đặt hàng (Place Order).
- **Đề xuất từ AI**:
  - Bổ sung `Fetch Cart API` (`GET /api/cart`) và `Remove from Cart API` (`DELETE /api/cart/{productId}`) sử dụng header `X-USER-ID`.
  - Thiết kế Entity `Order`, `OrderItem`, enum `OrderStatus`, quan hệ `@OneToMany`, `@ManyToOne` và `CascadeType.ALL`.
  - Xử lý nghiệp vụ `placeOrder()` với `@Transactional` để đảm bảo tính nguyên tử: kiểm tra tồn kho, trừ kho, tạo đơn và xóa giỏ hàng.
- **Kiểm chứng**:
  - Biên dịch và chạy thành công trên máy local.

---

## 2. Giai đoạn Giám sát (Spring Boot Actuator)
- **Mục tiêu**: Bổ sung monitoring, health check phục vụ DevSecOps / Docker liveness & readiness probe.
- **Đề xuất từ AI**:
  - Thêm `spring-boot-starter-actuator` vào `pom.xml`.
  - Cấu hình `application.yaml` mở các endpoint `/health`, `/metrics`, `/info`, `/beans`, `/shutdown`.
- **Kiểm chứng**:
  - Gọi `GET http://localhost:8080/actuator/health` trả về `{"status": "UP", ...}`.

---

## 3. Giai đoạn Dockerization & DevSecOps
- **Mục tiêu**: Đóng gói backend vào Docker Container an toàn, sẵn sàng chạy trong CI/CD.
- **Đề xuất từ AI**:
  - Sử dụng **Multi-stage build**: Stage 1 `maven:3.9.6-alpine` để build, Stage 2 `eclipse-temurin:21-jre-alpine` để chạy.
  - Áp dụng chuẩn **DevSecOps**: Tạo non-root user `spring:spring`, dùng `USER spring:spring` để chạy container, không chạy bằng `root`.
  - Tách layer `pom.xml` để tận dụng Docker layer cache.
- **Kiểm chứng**:
  - Build image `ecommerce-app:v1` dung lượng ~388MB.
  - Kết nối qua Docker network `ecommerce-net` với PostgreSQL container thành công.

---

## 4. Giai đoạn Chuẩn hóa kiến trúc (Fullstack Next.js 15 + Spring Boot)
- **Mục tiêu**: Cấu trúc lại repository theo chuẩn `PROJECT_STANDARD.md` Mục 12.
- **Thực hiện**:
  - Đổi tên `myapppdt` thành `backend/`.
  - Chuẩn bị thư mục `frontend/` cho Next.js 15.
  - Tạo cấu trúc `database/`, `infra/`, `scripts/`, `docs/`.

