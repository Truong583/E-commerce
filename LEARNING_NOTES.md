# 📚 Danh sách lỗi cần học - Dự án E-Commerce Spring Boot

> Đây là tổng hợp các lỗi thực tế tôi đã mắc phải trong quá trình xây dựng dự án.
> Mục tiêu: Hiểu **nguyên nhân gốc rễ** của từng lỗi để không mắc lại.

---

## 1. Type Mismatch — Lỗi kiểu dữ liệu không khớp

**Lỗi gặp phải:**
```
Type mismatch: cannot convert from User to List<User>
```

**Code sai:**
```java
public List<User> fetchUser(Long id) {
    for (User user : userList) {
        if (user.getId() == id) {
            return user; // ❌ trả về User nhưng khai báo List<User>
        }
    }
    // ❌ thiếu return ở cuối hàm
}
```

**Code đúng:**
```java
public User fetchUser(Long id) {
    for (User user : userList) {
        if (user.getId() != null && user.getId().equals(id)) {
            return user;
        }
    }
    return null;
}
```

**Bài học cần nhớ:**
- Kiểu dữ liệu khai báo ở **tên hàm** và giá trị `return` phải **khớp nhau tuyệt đối**.
- Hàm có kiểu trả về khác `void` thì **bắt buộc phải có `return`** ở mọi nhánh code.
- So sánh `Long` (wrapper class) phải dùng `.equals()`, **KHÔNG dùng `==`** (vì `==` so sánh địa chỉ ô nhớ, sẽ sai với số >= 128).

---

## 2. Cannot be resolved to a type — Thiếu Import

**Lỗi gặp phải:**
```
RequestMapping cannot be resolved to a type
UserResponse cannot be resolved to a type
```

**Nguyên nhân:**
Dùng annotation hoặc class của Spring/Java mà **không có dòng `import` tương ứng** ở đầu file.

**Cách sửa:**
```java
// Phải thêm import đúng class đang dùng
import org.springframework.web.bind.annotation.RequestMapping;
import com.myapp.myapp.dto.UserReponse;
```

**Bài học cần nhớ:**
- Trong Java, **mọi class/annotation từ package khác đều cần `import`**.
- IDE (VS Code, IntelliJ) có thể tự động thêm import bằng tổ hợp phím `Ctrl + Shift + O` (VS Code) hoặc `Alt + Enter` (IntelliJ).

---

## 3. Logic sai trong fetchAllUsers() — Gọi method không tồn tại

**Code sai:**
```java
public List<UserResponse> fetchAllUsers() {
    List<user> userList = UserReponse.findAll(); // ❌ UserReponse không có hàm findAll()
    return; // ❌ thiếu giá trị return
}
```

**Nguyên nhân:**
- Nhầm lẫn: `findAll()` là method của **Repository** (`userRepository`), không phải của DTO.
- Quên trả về giá trị sau `return`.

**Code đúng:**
```java
public List<UserReponse> fetchAllUsers() {
    return userRepository.findAll()          // lấy toàn bộ từ DB
            .stream()
            .map(this::mapToUserReponse)     // chuyển đổi sang DTO
            .toList();
}
```

**Bài học cần nhớ:**
- **Repository** (`UserRepository`) là nơi duy nhất giao tiếp với Database.
- **DTO** (`UserReponse`) chỉ là "túi đựng dữ liệu" để trả về cho Client, không có chức năng truy vấn DB.
- Luồng chuẩn: `Repository → Service → DTO → Controller → Client`.

---

## 4. DTO bị nhét JPA Annotation — Nhầm lẫn vai trò giữa Entity và DTO

**Code sai:**
```java
// ❌ File UserReponse.java (là DTO) nhưng lại có annotation của Entity/JPA
@Data
public class UserReponse {
    @GeneratedValue(strategy = GenerationType.IDENTITY) // ❌ chỉ dùng trong @Entity
    @Column(...)                                         // ❌ chỉ dùng trong @Entity
    @OneToOne(...)                                       // ❌ chỉ dùng trong @Entity
    private Long id;
}
```

**Code đúng:**
```java
// ✅ DTO chỉ cần @Data và các field, không cần JPA annotation
@Data
public class UserReponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private UserRole role;
    private AddressDTO address;
}
```

**Bài học cần nhớ:**
- **`@Entity`**: Là lớp ánh xạ trực tiếp vào bảng Database. Dùng các annotation JPA (`@Id`, `@Column`, `@OneToOne`...).
- **DTO (Data Transfer Object)**: Chỉ là lớp trung gian mang dữ liệu ra ngoài cho Client. Chỉ cần `@Data` của Lombok.
- Hai loại này **không được lẫn lộn**.

---

## 5. Kiểu trả về của `setId()` không khớp

**Code sai:**
```java
reponse.setId(String.valueOf(user.getId())); // ❌ setId() nhận Long nhưng truyền String
```

**Code đúng:**
```java
response.setId(user.getId()); // ✅ getId() trả về Long, setId() nhận Long — khớp nhau
```

**Bài học cần nhớ:**
- Kiểu dữ liệu của **getter** bên nguồn và **setter** bên đích phải khớp nhau.
- Chỉ dùng `String.valueOf()` khi field đích thực sự là `String`.

---

## 6. `@Autowired` vs `@RequiredArgsConstructor` — Cách inject dependency

**Code cũ (vẫn chạy được nhưng không chuẩn):**
```java
@RestController
public class UserController {
    @Autowired
    private UserService userService; // inject qua field
}
```

**Code chuẩn hơn (được khuyến nghị hiện nay):**
```java
@RestController
@RequiredArgsConstructor // Lombok tự tạo constructor với tất cả field là `final`
public class UserController {
    private final UserService userService; // inject qua constructor
}
```

**Bài học cần nhớ:**
- `@Autowired` trực tiếp vào field là cách cũ, khó viết Unit Test.
- Dùng `@RequiredArgsConstructor` + `private final` là cách **được Spring và cộng đồng khuyến nghị** hiện nay.

---

## 7. So sánh `Optional` sai cách

**Code sai:**
```java
// ❌ Optional không bao giờ là null, nên if (user == null) không bao giờ đúng
Optional<User> user = userService.fetchUser(id);
if (user == null) {
    return ResponseEntity.notFound().build();
}
```

**Code đúng:**
```java
// ✅ Trả về DTO trực tiếp từ Service, kiểm tra null bình thường
UserReponse user = userService.fetchUser(id);
if (user == null) {
    return ResponseEntity.notFound().build();
}
```

**Bài học cần nhớ:**
- `Optional<T>` là một "hộp" có thể chứa hoặc không chứa giá trị, bản thân nó **không bao giờ là `null`**.
- Nếu muốn dùng `Optional`, phải kiểm tra bằng `.isPresent()` hoặc `.orElse()`.
- Trong REST API Controller, tốt hơn là để Service trả về `null` hoặc DTO trực tiếp.

---

## 8. Git — Không có commit mà đã push

**Lỗi gặp phải:**
```
error: src refspec main does not match any
error: failed to push some refs to 'https://github.com/...'
```

**Nguyên nhân:**
Push lên GitHub khi chưa có bất kỳ **commit** nào. Nhánh `main` chỉ tồn tại thực sự sau commit đầu tiên.

**Quy trình đúng:**
```bash
git add .                          # 1. Stage tất cả file
git commit -m "Initial commit"     # 2. Tạo commit (lúc này nhánh mới tồn tại)
git push -u origin main            # 3. Mới push lên được
```

**Bài học cần nhớ:**
- **Thứ tự bắt buộc:** `add` → `commit` → `push`.
- `git branch` không hiện gì = chưa có commit nào = nhánh chưa thực sự được tạo.

---

## 📌 Checklist tự kiểm tra khi code Spring Boot

- [ ] Kiểu trả về của hàm và `return` có **khớp nhau** không?
- [ ] Mọi class/annotation có được **import** đầy đủ chưa?
- [ ] **Entity** (`@Entity`) và **DTO** có bị nhầm lẫn annotation không?
- [ ] So sánh **`Long`, `String`, Object** phải dùng `.equals()`, không dùng `==`.
- [ ] `findAll()`, `findById()`, `save()` chỉ gọi từ **Repository**, không gọi từ DTO.
- [ ] Dùng `@RequiredArgsConstructor` + `private final` thay cho `@Autowired`.
- [ ] Trước khi `git push` phải có `git add` và `git commit` trước.

