# Playbook Vibe Coding: Lộ Trình 10 Buổi Xây Dựng Mọi Ứng Dụng Web Thương Mại

> **Mục tiêu:** Cung cấp khung xương và đường lối hành động thực chiến để 1 người kết hợp với AI (Antigravity, Claude Code, Cursor...) xây dựng **bất kỳ hệ thống Web thương mại nào** (E-commerce, Booking, SaaS, CRM, EdTech...) đạt chuẩn chạy thật (Production-ready), tránh hoàn toàn tình trạng "vibe coding tới đâu hay tới đó" gây sập hệ thống.

---

## 0. Luật Vận Hành Cốt Lõi (Áp dụng xuyên suốt 10 buổi)

1. **Vòng lặp bất biến cho mọi tác vụ:**
   `/plan` (AI lập kế hoạch & liệt kê file bị ảnh hưởng) → **Bạn duyệt** → **Build** → **Verify** (chạy lệnh thật & bấm test) → **`git commit`** (lưu mốc hồi sinh) → **New Conversation** (làm sạch ngữ cảnh).
2. **Đóng gói tri thức thay vì nhắc lại:**
   * `AGENTS.md` (ở thư mục gốc): Mục lục dự án, tech stack, quy ước đặt tên, luật bảo mật cứng.
   * `.agent/skills/`: Đóng gói các quy trình lặp lại (ví dụ: `verify-and-report` để tự chạy test/lint, `frontend-design` để giữ đồng bộ gu thẩm mỹ).
3. **Kỷ luật Debug với AI:**
   * **Không ra lệnh cộc lốc** kiểu *"Lỗi rồi, sửa đi"*.
   * **Luôn đưa bằng chứng:** Lỗi giao diện → chụp ảnh màn hình dán thẳng vào chat; Lỗi logic/BE → copy nguyên cụm log/stacktrace.
   * **Chặn sửa mù:** Nếu AI sửa 2 lần vẫn lỗi hoặc bắt đầu sửa lan man sang file không liên quan → chạy `git checkout .`, mở chat mới và bắt AI tìm nguyên nhân gốc (root cause) trước khi đụng vào code.
   * **Self-Annealing:** Mỗi khi gặp lỗi hệ thống dễ lặp lại, ghi 1 dòng vào mục `Lessons Learned` trong `SKILL.md` để AI tự tránh ở các bước sau.

---

## BUỔI 01: Khởi động, Hạ tầng, `AGENTS.md` & Deploy Sớm (GĐ0)

**Mục tiêu thực tế:** Có bộ khung chạy được bằng 1 lệnh duy nhất, bảo vệ bí mật ngay từ commit đầu tiên và có môi trường trực tuyến (HTTPS) ngay ngày đầu.

### Các hành động cần làm
1. **Khởi tạo Repo & Chặn lộ Secret:** Tạo Git repo (nhánh `main` và `dev`), tạo `.gitignore` (chặn `.env`, thư mục build/dependencies) và `.env.example` trước khi viết bất kỳ dòng code nào.
2. **Thiết lập "Não bộ" cho AI:** Tạo `AGENTS.md` (mô tả cấu trúc thư mục, tech stack, luật bảo mật) và tạo sẵn 2 skill nền tảng trong `.agent/skills/` (`verify-and-report` và `frontend-design`).
3. **Đóng gói Hạ tầng (Docker / Local Dev):** Tạo `docker-compose.yml` (Database + Backend + Frontend), dùng `Dockerfile` multi-stage chạy bằng user `non-root`, không mở port Database ra mạng public.
4. **Dựng CI Gate sớm:** Cấu hình GitHub Actions tự động chạy quét bí mật (`Gitleaks`), kiểm tra kiểu dữ liệu/lint và biên dịch mỗi khi push code.
5. **Deploy Trang chào (Smoke Deploy):** Đưa một trang chào + endpoint `/api/health` (kiểm tra kết nối DB) lên môi trường trực tuyến qua HTTPS để đảm bảo đường ống triển khai thông suốt từ đầu.

### Prompt mẫu cho AI
```text
/plan Khởi tạo khung dự án Web gồm frontend/, backend/ và docker-compose.yml (Database).
Yêu cầu:
- Tạo .gitignore và .env.example trước tiên.
- Dockerfile multi-stage, chạy non-root user, có healthcheck.
- Tạo trang chào và endpoint /api/health kiểm tra kết nối Database.
- Liệt kê danh sách file sẽ tạo trước khi thực hiện.
```

### Kiểm chứng (Verify)
* Chạy 1 lệnh (`docker compose up -d --build`) → toàn bộ dịch vụ `Up (healthy)`.
* Mở được URL trực tuyến (HTTPS) và `/api/health` báo kết nối DB thành công.
* Kiểm tra lịch sử Git sạch 100%, không chứa file `.env` hay mật khẩu thật.

---

## BUỔI 02: Phân tích Nghiệp vụ, Chốt Spec & Gu Thẩm Mỹ (GĐ1)

**Mục tiêu thực tế:** Không code mò. Chốt rõ hệ thống giải quyết bài toán gì, ai dùng, phạm vi MVP và gu giao diện trước khi viết code tính năng.

### Các hành động cần làm
1. **Khảo sát & Lấy mẫu (Benchmark):** Chọn 2 sản phẩm thương mại thật cùng lĩnh vực — ghi nhận luồng người dùng hay của họ và chụp ảnh màn hình các trang chính để làm mẫu UI.
2. **Chốt Vai trò (Actors):** Xác định tối thiểu 3 vai trò có quyền hạn khác biệt thực sự (áp dụng **phép thử xóa vai trò**: nếu xóa 1 vai trò mà không luồng nghiệp vụ nào bị đứt thì vai trò đó là thừa).
3. **Viết Đặc tả `docs/SPEC.md`:**
   * Liệt kê 20+ yêu cầu chức năng chia theo 3 mức ưu tiên (MVP bắt buộc / Mở rộng / Loại khỏi phạm vi).
   * Yêu cầu phi chức năng **phải có con số đo được** (ví dụ: phản hồi API < 300ms, hỗ trợ 50 request đồng thời, Lighthouse > 90 — cấm viết chung chung kiểu "web phải nhanh").
4. **Đặc tả 5–8 Luồng trọng yếu (Use Cases):** Mỗi luồng bắt buộc có đủ 3 nhánh: **Luồng chính** (thành công), **Luồng thay thế**, và **Luồng ngoại lệ** (lỗi mạng, dữ liệu sai, hết suất/hết hàng, thiếu quyền).
5. **Chốt Design System:** Ghi rõ bảng màu (mã Hex), cặp font chữ, phong cách bố cục vào `.agent/skills/frontend-design/SKILL.md`.

### Prompt mẫu cho AI
```text
/plan Dựa trên ý tưởng dự án [Tên & mô tả ngắn dự án], hãy tạo file docs/SPEC.md gồm:
1. Bảng vai trò người dùng (tối thiểu 3 vai trò khác biệt thực chất về quyền hạn).
2. Danh sách 20+ yêu cầu chức năng chia theo MVP và Phase 2.
3. Đặc tả chi tiết 6 luồng nghiệp vụ trọng yếu (đủ Luồng chính, Luồng thay thế và Luồng ngoại lệ).
4. Yêu cầu phi chức năng có chỉ tiêu định lượng rõ ràng.
```

### Kiểm chứng (Verify)
* Đọc lại `docs/SPEC.md`: mọi vai trò đều qua được phép thử xóa vai trò; mọi luồng đều có kịch bản xử lý lỗi; không còn yêu cầu mơ hồ.

---

## BUỔI 03: Thiết kế Cơ sở Dữ liệu (ERD), Seed Data & Hợp đồng API (GĐ2)

**Mục tiêu thực tế:** Dữ liệu chuẩn ngay từ gốc (không sai số tài chính, không chậm khi dữ liệu lớn) và Frontend – Backend nói chung một ngôn ngữ.

### Các hành động cần làm
1. **Thiết kế ERD & Schema:** Tối thiểu 6 thực thể nghiệp vụ + các bảng lõi (`users`, `roles/permissions`, `audit_logs`, `sessions`).
   * *Luật kỹ thuật bắt buộc:* Tên bảng số nhiều chữ thường; cột tiền tệ/tài chính **bắt buộc dùng `DECIMAL/NUMERIC`** (cấm `float`/`double`); đánh **Index** ngay cho toàn bộ khóa ngoại và các cột hay tìm kiếm/lọc.
2. **Viết Migration & Seed Data:** Tạo kịch bản dựng lược đồ và nạp dữ liệu mẫu (đủ tài khoản cho mọi vai trò và dữ liệu mẫu để test luồng chính).
3. **Chốt Hợp đồng API (`docs/API_CONTRACT.md` / OpenAPI):**
   * Quy ước URL dùng danh từ số nhiều (`/api/resources`), không dùng động từ trong URL CRUD cơ bản.
   * Thống nhất mã HTTP (`200`, `201`, `400`, `401`, `403`, `404`, `409`, `422`) và **1 cấu trúc JSON báo lỗi duy nhất** cho toàn hệ thống.
4. **Lập Ma trận Phân quyền:** Bảng đối chiếu mọi chức năng/API với từng vai trò — mọi ô *"Không được phép"* sẽ trở thành 1 test case bảo mật ở Buổi 4 & 8.

### Prompt mẫu cho AI
```text
/plan Dựa trên docs/SPEC.md, hãy thiết kế:
1. Database Schema & Migration (dùng DECIMAL cho tiền tệ, đánh index đầy đủ cho khóa ngoại và cột tìm kiếm).
2. Script Seed dữ liệu mẫu cho đầy đủ các vai trò và thực thể chính.
3. File docs/API_CONTRACT.md gồm danh sách endpoint, JSON response/error thống nhất và Ma trận phân quyền.
```

### Kiểm chứng (Verify)
* Xóa sạch DB local, chạy lại migration + seed từ đầu → thành công 0 lỗi.
* Mở được tài liệu OpenAPI/Swagger (nếu dùng) và kiểm tra khớp 100% giữa Schema và API Contract.

---

## BUỔI 04: Dựng Khung 3 Tầng, Xác thực & Phân quyền 2 Lớp (GĐ3)

**Mục tiêu thực tế:** Xây nền móng kiến trúc sạch để dễ bảo trì và khóa chặt cửa bảo mật trước khi code hàng loạt tính năng.

### Các hành động cần làm
1. **Kiến trúc 3 tầng rõ ràng:** Tách bạch `Presentation/Controller` (nhận & validate input) → `Business/Service` (xử lý nghiệp vụ) → `Data Access/Repository` (truy vấn tham số hóa). **Cấm tuyệt đối** viết truy vấn DB trực tiếp trong tầng giao diện hoặc Controller.
2. **Tầng Xử lý Lỗi Tập trung (Global Exception Handler):** Bắt mọi ngoại lệ ở 1 nơi duy nhất, trả về đúng cấu trúc JSON lỗi đã chốt ở Buổi 3 và ẩn toàn bộ chi tiết kỹ thuật (stacktrace, SQL error).
3. **Xác thực An toàn (Authentication):** Đăng ký, đăng nhập, đăng xuất. Mật khẩu băm bằng **bcrypt** hoặc **Argon2** (cấm MD5/SHA thuần). Cookie phiên bật `HttpOnly`, `SameSite`, `Secure` (hoặc JWT có thời hạn ngắn + cơ chế refresh/revoke).
4. **Phân quyền 2 lớp (Authorization):**
   * **Lớp 1 — Quyền chức năng (RBAC):** Kiểm tra vai trò ở tầng cắt ngang (Middleware / Guard) trước khi vào logic.
   * **Lớp 2 — Quyền trên đối tượng (Ownership / Chống IDOR):** Kiểm tra ở tầng Service xem người dùng hiện tại có thực sự sở hữu bản ghi đó (hoặc là Admin) hay không.
5. **Làm 1 Endpoint mẫu đi trọn 3 tầng** để làm khuôn cho toàn bộ Buổi 5–7.

### Prompt mẫu cho AI
```text
/plan Dựng khung kiến trúc 3 tầng, Global Exception Handler và hệ thống Auth/Authorization:
- Băm mật khẩu bằng bcrypt/Argon2, cấu hình cookie/token an toàn.
- Tạo lớp kiểm tra quyền chức năng (RBAC) và mẫu kiểm tra quyền sở hữu đối tượng (chống IDOR).
- Hiện thực 1 endpoint mẫu đi trọn 3 tầng kèm validate dữ liệu đầu vào.
```

### Kiểm chứng (Verify)
* Gọi API cần xác thực khi chưa đăng nhập → trả `401`.
* Dùng tài khoản thiếu quyền gọi API Admin → trả `403`.
* **Test truy cập chéo (IDOR):** Tài khoản A tạo 1 bản ghi, dùng tài khoản B (cùng vai trò) gọi thẳng ID bản ghi của A → phải bị chặn (`403` hoặc `404`).
* Kiểm tra trực tiếp trong DB: cột mật khẩu là chuỗi băm, không phải text thuần.

---

## BUỔI 05: Nghiệp vụ Cốt lõi Phần 1 — Luồng Chính, CRUD & Transaction (GĐ4)

**Mục tiêu thực tế:** Hiện thực trọn vẹn các luồng nghiệp vụ sống còn nhất của sản phẩm để người dùng có thể sử dụng được từ đầu đến cuối.

### Các hành động cần làm
1. **Hiện thực 2 Luồng nghiệp vụ cốt lõi đầu tiên:** Đi trọn vẹn đầu–cuối qua nhiều bước và nhiều vai trò theo đúng `docs/SPEC.md` (bao gồm cả luồng thay thế và ngoại lệ).
2. **Hoàn thiện CRUD trên toàn bộ thực thể chính:** Tạo, Đọc, Sửa, Xóa kèm phân trang cơ bản.
3. **Validation phía Server (Bắt buộc):** Không bao giờ chỉ validate ở trình duyệt — mọi API/Server Action phải validate lại bằng schema (Zod, Bean Validation `@Valid`, Pydantic...).
4. **Giao dịch Cơ sở Dữ liệu (Database Transaction):** Mọi thao tác ghi đụng tới từ 2 bảng trở lên (ví dụ: tạo đơn + trừ kho; đặt lịch + khóa khung giờ; chuyển khoản + ghi sổ) **bắt buộc bọc trong 1 Transaction** để lỗi giữa chừng là hoàn nguyên (rollback) toàn bộ.
5. **Phát hành sớm:** Deploy bản chạy được lên môi trường trực tuyến/staging để test thật.

### Prompt mẫu cho AI
```text
/plan Hiện thực 2 luồng nghiệp vụ cốt lõi [Tên luồng 1, Tên luồng 2] và CRUD cơ bản theo docs/SPEC.md.
Yêu cầu:
- Tuân thủ kiến trúc 3 tầng, tính toán dữ liệu nhạy cảm hoàn toàn ở phía Server.
- Bọc mọi thao tác ghi nhiều bảng trong Database Transaction.
- Validate toàn bộ dữ liệu đầu vào ở phía Server.
```

### Kiểm chứng (Verify)
* Chạy trọn vẹn 2 luồng từ giao diện thật (không chỉ test API rời rạc).
* Gửi dữ liệu sai / thiếu trường / số âm → Server chặn và trả `400/422`.
* Thử gây lỗi giữa chừng trong thao tác ghi nhiều bảng → xác nhận DB hoàn nguyên sạch, không để lại dữ liệu rác/mâu thuẫn.

---

## BUỔI 06: Nghiệp vụ Cốt lõi Phần 2 — Thuật toán Đặc thù & Đồng thời (GĐ4)

**Mục tiêu thực tế:** Xử lý bài toán kỹ thuật khó nhất của ứng dụng thương mại — đảm bảo hệ thống **không bao giờ sai dữ liệu khi nhiều người bấm cùng một lúc**.

### Các hành động cần làm
1. **Hoàn thiện Luồng nghiệp vụ cốt lõi thứ 3** (đủ bộ luồng giá trị cốt lõi của sản phẩm).
2. **Hiện thực Thuật toán Đặc thù của bài toán** (chọn đúng khung phù hợp với web của bạn):
   * *Chống trừ trùng / Quá tồn kho* (E-commerce, Ví điện tử).
   * *Giữ chỗ có thời hạn & Tự nhả suất* (Đặt vé, Đặt lịch, Khách sạn).
   * *Máy trạng thái nghiêm ngặt (State Machine)* (Quy trình duyệt đơn, Giao hàng, Ticket — chuyển trạng thái sai trả `422`).
   * *Xử lý Webhook Idempotent* (Cổng thanh toán gửi lặp thông báo vẫn chỉ cộng tiền/duyệt đơn đúng 1 lần).
3. **Khóa ở mức Database & Ràng buộc Bất biến (Invariants):**
   * **Cấm** kiểu đọc lên RAM kiểm tra `if (con_hang)` rồi mới ghi (sẽ hỏng khi có 2 người bấm cùng lúc).
   * Dùng khóa hàng (`SELECT ... FOR UPDATE`), Optimistic Locking (`version`), hoặc câu lệnh Atomic Update (`UPDATE ... SET qty = qty - 1 WHERE id = ? AND qty >= 1`).
   * Thêm ràng buộc cứng ngay tại DB (`CHECK (quantity >= 0)`, `UNIQUE` trên khung giờ đặt) để bảo vệ dữ liệu ngay cả khi code ứng dụng có bug.

### Prompt mẫu cho AI
```text
/plan Hiện thực luồng nghiệp vụ thứ 3 và xử lý bài toán truy cập đồng thời (concurrency):
1. Thêm ràng buộc bất biến (CHECK / UNIQUE) ngay ở mức Database.
2. Dùng khóa hàng hoặc atomic update cho thao tác tranh chấp tài nguyên [tên tài nguyên].
3. Áp dụng State Machine chặn mọi bước chuyển trạng thái không hợp lệ (trả 422).
```

### Kiểm chứng (Verify)
* **Test đồng thời (Concurrency Test):** Viết script gửi **50 request song song** tranh giành cùng 1 tài nguyên hữu hạn (ví dụ còn đúng 1 suất / 1 sản phẩm) → số request thành công phải **đúng bằng số suất khả dụng**, dữ liệu DB không bao giờ âm hoặc trùng lặp.
* Thử chuyển trạng thái sai quy tắc → Server trả `422`.

---

## BUỔI 07: Tìm kiếm, Báo cáo, Upload An toàn, Audit Log & Tân trang UI (GĐ4)

**Mục tiêu thực tế:** Hoàn thiện các tiện ích quản trị thực tế và nâng tầm giao diện đạt chuẩn thương hiệu thương mại.

### Các hành động cần làm
1. **Tìm kiếm, Lọc & Phân trang Server-side:**
   * Lọc nhiều điều kiện kết hợp + sắp xếp phía Server.
   * **Bắt buộc:** Giới hạn kích thước trang tối đa ở phía Server (ví dụ `max limit = 50`) và luôn có **tiêu chí sắp xếp phụ theo khóa chính (`id`)** để không bị lặp hoặc sót bản ghi giữa các trang.
2. **Báo cáo Thống kê & Xuất tệp:** Viết truy vấn tổng hợp trực tiếp bằng SQL (`GROUP BY`, `SUM`, `COUNT` theo thời gian — cấm tải hết về vòng lặp trên RAM), hiển thị biểu đồ trực quan và cho phép xuất tệp CSV/Excel chuẩn (không vỡ cột khi dữ liệu có dấu phẩy).
3. **Tải tệp (File Upload) An toàn:** Kiểm tra **chữ ký tệp thực (magic bytes / MIME)** thay vì chỉ tin đuôi file, giới hạn dung lượng, đổi tên ngẫu nhiên (UUID) và lưu ngoài thư mục thực thi.
4. **Nhật ký Hệ thống (Audit Log):** Tự động ghi lại các hành vi nhạy cảm (đăng nhập thất bại, thay đổi quyền, xóa dữ liệu quan trọng) kèm giao diện tra cứu cho Admin.
5. **Tân trang UI/UX bằng Skill:** Dùng `/frontend-design` nâng cấp đồng bộ toàn bộ màn hình người dùng. Tự mở web, bật `F12` chế độ Mobile (`390px`), chỗ nào lệch/xấu **chụp ảnh dán vào chat** cho AI sửa.

### Prompt mẫu cho AI
```text
/plan Hoàn thiện lớp tiện ích và báo cáo:
1. Tìm kiếm, lọc nhiều điều kiện và phân trang server-side (có giới hạn page size tối đa và sắp xếp phụ theo id).
2. 3 báo cáo thống kê bằng truy vấn tổng hợp SQL, có biểu đồ và xuất CSV.
3. Upload file kiểm tra chữ ký file thực + Audit Log ghi nhận hành vi nhạy cảm.
```

### Kiểm chứng (Verify)
* Gửi `size=99999` → Server tự ép về mức giới hạn tối đa.
* Đổi đuôi 1 file `.js` hoặc `.exe` thành `.png` rồi upload → Hệ thống từ chối.
* Soi giao diện trên Desktop và Mobile (Light/Dark mode) → không tràn ngang, ảnh không méo, hiệu ứng mượt.

---

## BUỔI 08: Gia cường Bảo mật Thực chiến — 12 Rủi ro Bắt buộc (GĐ5)

**Mục tiêu thực tế:** Thực hiện Security Audit toàn diện theo chuẩn DevSecOps và chứng minh hệ thống chống được 12 lỗ hổng web phổ biến nhất.

### Các hành động cần làm
Yêu cầu AI dùng `/plan` **Audit toàn repo trước (chỉ liệt kê), rồi vá lần lượt**:
1. **SQL Injection:** Xác nhận 100% truy vấn tham số hóa, không ghép chuỗi từ input.
2. **XSS (Cross-Site Scripting):** Escape đầu ra, kiểm soát chặt các chỗ render HTML thô.
3. **CSRF & Open Redirect:** Bảo vệ các thao tác thay đổi trạng thái; chặn redirect sang tên miền lạ.
4. **IDOR (Truy cập chéo đối tượng):** Rà soát lại toàn bộ endpoint có tham số `id`.
5. **Broken Access Control (RBAC):** Rà soát mọi API/Server Action nhạy cảm (không chỉ ẩn nút trên UI).
6. **Lưu mật khẩu an toàn:** Đảm bảo 100% dùng bcrypt/Argon2.
7. **Quản lý phiên (Session/JWT):** Hết hạn hợp lý, cờ cookie an toàn (`HttpOnly`, `Secure`, `SameSite`).
8. **Upload tệp an toàn:** Đã kiểm tra chữ ký tệp và dung lượng.
9. **Rò rỉ thông tin qua lỗi (Error Masking):** Tắt hoàn toàn stacktrace/debug trên môi trường Production.
10. **Chống dò mật khẩu (Rate Limiting):** Giới hạn số lần đăng nhập sai liên tiếp (`429 Too Many Requests`).
11. **Lộ bí mật trong mã nguồn:** Xóa sạch mật khẩu/key hardcode; chạy `Gitleaks` quét toàn bộ lịch sử Git.
12. **Thẻ tiêu đề bảo mật (Security Headers) & Container:** Bật `CSP`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `HSTS`; quét Docker image bằng **Trivy**.

### Prompt mẫu cho AI
```text
/plan Thực hiện Security Audit toàn bộ mã nguồn theo 12 nhóm rủi ro (SQLi, XSS, CSRF, IDOR, RBAC, Password, Session, Upload, Error Masking, Rate Limit, Secrets, Security Headers).
Bước 1: Chỉ quét và lập bảng chỉ rõ file/dòng có rủi ro. Tuyệt đối chưa sửa code.
```

### Kiểm chứng (Verify)
* CI/CD (Gitleaks + Trivy) xanh 100%.
* Thử gửi payload XSS/SQLi và thử đăng nhập sai liên tiếp → hệ thống chặn đúng kịch bản.
* Kiểm tra Response Headers trên trình duyệt thấy đủ các Security Headers.

---

## BUỔI 09: Tối ưu Hiệu năng, SEO, Accessibility & Kiểm thử Tự động (GĐ5)

**Mục tiêu thực tế:** Đảm bảo web chạy nhanh khi dữ liệu phình to, thân thiện với Google/người dùng và có bộ test tự động chống lỗi hồi quy.

### Các hành động cần làm
1. **Đo & Tối ưu Hiệu năng (Data lớn):**
   * Nạp thử **5.000+ bản ghi** vào bảng chính (đo trên vài chục bản ghi không có ý nghĩa).
   * Đo thời gian phản hồi trung vị (50 lần gọi) trên 5 endpoint nặng nhất.
   * Xem kế hoạch thực thi (`EXPLAIN ANALYZE`), bổ sung Index còn thiếu, diệt lỗi **N+1 query**, chạy song song các tác vụ độc lập (`Promise.all`), áp dụng bộ nhớ đệm (Cache) cho dữ liệu ít thay đổi.
2. **Tối ưu Frontend, SEO & Accessibility (WCAG 2.1 AA):**
   * Tối ưu ảnh (`sizes`, `priority`, không nhảy layout CLS = 0), chỉ dùng CSS `transform`/`opacity` cho chuyển động 60fps.
   * Bổ sung thẻ meta động, `sitemap.xml`, `robots.txt`.
   * Kiểm tra Accessibility: `alt` cho ảnh, `label` cho form, độ tương phản chữ đạt chuẩn, có chỉ báo focus để điều khiển toàn bộ luồng chính **chỉ bằng bàn phím** (`Tab`/`Enter`).
3. **Hoàn thiện Bộ Kiểm thử Tự động (25+ Test Cases):** Bao phủ đủ 3 nhóm: Luồng thành công (Happy path), Dữ liệu biên/Lỗi (Edge cases), và Phân quyền (`401/403`).

### Prompt mẫu cho AI
```text
/plan Tối ưu hiệu năng và hoàn thiện bộ kiểm thử tự động:
1. Rà soát và tối ưu các truy vấn chậm (diệt N+1, thêm index, dùng Promise.all cho các tác vụ song song).
2. Bổ sung SEO (metadata động, sitemap, robots) và rà soát tiêu chí Accessibility (alt, label, focus state).
3. Viết bộ test tự động (tối thiểu 25 test cases) bao phủ luồng chính, dữ liệu biên và phân quyền.
```

### Kiểm chứng (Verify)
* Đo lại hiệu năng sau tối ưu thấy thời gian phản hồi giảm rõ rệt, `EXPLAIN ANALYZE` đã chuyển từ quét toàn bảng (`Seq Scan`) sang dùng Index (`Index Scan`).
* Chạy Lighthouse đạt điểm cao ở cả Performance, Accessibility và SEO.
* Toàn bộ 25+ test cases, `typecheck` và `lint` đều **PASS**.

---

## BUỔI 10: Dọn dẹp, Đóng gói Production, Backup & Phép thử Máy sạch (GĐ6)

**Mục tiêu thực tế:** Codebase sạch sẽ, có phương án cứu dữ liệu khi sự cố và bất kỳ ai (hoặc server mới) cũng dựng chạy được hệ thống trong dưới 15 phút.

### Các hành động cần làm
1. **Refactor & Dọn rác lần cuối:** Chạy Audit tìm dead code, file thừa, import không dùng, `console.log`/`System.out.println` thừa → xóa an toàn từng nhóm và chạy lại toàn bộ test.
2. **Sao lưu & Kiểm chứng Phục hồi DB:** Viết script backup Database (`pg_dump` / `mysqldump`) và **chạy thử phục hồi (restore) lên một DB trống hoàn toàn** để chắc chắn file backup không bị hỏng.
3. **Hoàn thiện Tài liệu Vận hành:** Cập nhật `README.md` (kiến trúc, biến môi trường trong `.env.example`, hướng dẫn chạy 1-click, lệnh backup/restore) và cập nhật `AGENTS.md` phản ánh đúng trạng thái cuối cùng.
4. **Phép thử Máy sạch (Clean Machine Test):** Clone repo sang một thư mục hoàn toàn mới (hoặc máy khác), xóa sạch cache, chỉ làm theo đúng hướng dẫn trong `README.md` để dựng chạy toàn bộ hệ thống.

### Prompt mẫu cho AI
```text
/plan Chuẩn bị đóng gói bàn giao Production:
1. Quét và liệt kê dead code, log rác, file thừa còn sót lại.
2. Đối chiếu .env.example với toàn bộ biến môi trường đang dùng trong code.
3. Cập nhật README.md với hướng dẫn cài đặt từ đầu (Clean Machine) và quy trình backup/restore Database.
```

### Kiểm chứng (Verify)
* Phép thử máy sạch dựng chạy thành công từ đầu trong vòng < 15 phút, đăng nhập và chạy mượt mọi vai trò.
* Phục hồi bản sao lưu sang DB trống thấy đủ 100% dữ liệu.

---

## Bảng Theo Dõi Nhanh Tiến Độ (Dùng cho mọi dự án Web)

| Buổi | Giai đoạn | Trọng tâm hành động | Trạng thái |
| :---: | :---: | :--- | :---: |
| **01** | GĐ0 | Hạ tầng Docker non-root, `.gitignore`, `AGENTS.md`, CI Gate, Deploy sớm | `[ ]` |
| **02** | GĐ1 | Khảo sát, Actors, `SPEC.md` (20+ FR, NFR có số đo), Design System | `[ ]` |
| **03** | GĐ2 | ERD (Decimal, Index), Migration/Seed, API Contract, Ma trận phân quyền | `[ ]` |
| **04** | GĐ3 | Kiến trúc 3 tầng, Global Error Handler, Auth (bcrypt), RBAC + IDOR | `[ ]` |
| **05** | GĐ4 | 2 Luồng nghiệp vụ cốt lõi, CRUD, Server Validation, DB Transaction | `[ ]` |
| **06** | GĐ4 | Luồng thứ 3, Thuật toán đặc thù, Khóa đồng thời (50 req song song) | `[ ]` |
| **07** | GĐ4 | Search/Pagination server-side, 3 Báo cáo SQL, Upload an toàn, Audit Log, UI | `[ ]` |
| **08** | GĐ5 | Security Audit & vá 12 rủi ro bắt buộc (Gitleaks, Trivy, Headers, Rate Limit) | `[ ]` |
| **09** | GĐ5 | Hiệu năng (5.000+ rows, Index, Cache), SEO, WCAG 2.1 AA, 25+ Tests | `[ ]` |
| **10** | GĐ6 | Dọn rác, Backup & Restore DB, `README.md`, Phép thử máy sạch | `[ ]` |