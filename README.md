# ZenflowYOGA — Hệ thống Quản lý & Đăng ký Lớp Yoga / Khóa học Online (Chuẩn SRS v1.1)

Hệ thống Full-Stack **ZenflowYOGA** xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL** (Backend REST API) kết hợp **HTML5 + CSS3 + Vanilla ES Modules** (Frontend đa trang không cần cài đặt `node_modules`), bám sát đặc tả **`SRS_v1.1` (Mục `2.1` – `2.18`)** cùng các luồng thanh toán, đánh giá thực tế, tải lên Media (Ảnh/Video) và hủy gói hoàn tiền theo tỷ lệ buổi tập.

---

## 1. Công nghệ & Cấu trúc Thư mục

- **Backend (`backend/`):** Java 17 · Spring Boot 3.3.5 · Spring Security (JWT + RBAC 7 vai trò) · Spring Data JPA · OpenAPI/Swagger 3 · Maven
- **Frontend (`frontend/`):** HTML5 · CSS3 Design Tokens (`Lora` + `Be Vietnam Pro`) · JavaScript ES Modules thuần (`10` trang giao diện, kết nối trực tiếp REST API)
- **Database (`database/`):** PostgreSQL 16+ (Schema chuẩn SRS v1.1 + bảng `course_reviews`, `cancellation_requests`, `class_registrations`, index & view doanh thu `vw_confirmed_revenue_by_course`)
- **Scripts tiện ích (`scripts/`):** `init-db.ps1`, `run-backend.ps1`, `run-frontend.ps1`, `backup-db.ps1`, `restore-db.ps1`
- **Kiểm thử (`tests/` & `backend/src/test/`):** JUnit 5 + MockMvc Integration Tests & Postman Collection (`tests/postman/ZenFlow_Yoga_API.postman_collection.json`)

---

## 2. Hướng dẫn Cài đặt & Chạy Chương trình (Từ A – Z)

### 2.1. Yêu cầu môi trường (Prerequisites)
1. **Java JDK 17+** — kiểm tra bằng `java -version`
2. **Apache Maven 3.8+** — kiểm tra bằng `mvn -version`
3. **PostgreSQL 16+** (chạy local mặc định cổng `5432`) **hoặc** **Docker Desktop**
4. **Node.js** hoặc **Python 3** hoặc tiện ích **VS Code Live Server** (để mở giao diện Frontend tại cổng `5500`)

---

### 2.2. Cách 1: Chạy trực tiếp trên máy Local (Khuyến nghị khi phát triển & demo đồ án)

#### Bước 1: Clone dự án và chuyển sang nhánh `TESTING`
```powershell
git clone <URL_REPOSITORY_CUA_NHOM>
cd DoAnQuanLyDuAn
git checkout TESTING
```

#### Bước 2: Khởi tạo Cơ sở dữ liệu PostgreSQL (`zenflow_yoga_v2`)

- **Cách tự động bằng Script PowerShell** *(hệ thống sẽ hỏi mật khẩu `postgres`, tự tạo DB, chạy schema/seed và cập nhật `backend/.env`)*:
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\init-db.ps1
  ```

- **Hoặc tạo thủ công bằng pgAdmin 4 / `psql`**:
  1. Tạo database rỗng tên `zenflow_yoga_v2`:
     ```sql
     CREATE DATABASE zenflow_yoga_v2;
     ```
  2. *(Tùy chọn)* Chạy trước bộ script SQL chuẩn trong thư mục `database/`:
     ```powershell
     psql -U postgres -d zenflow_yoga_v2 -f database/schema/001_create_tables.sql
     psql -U postgres -d zenflow_yoga_v2 -f database/migrations/002_add_indexes_and_views.sql
     psql -U postgres -d zenflow_yoga_v2 -f database/seeds/001_seed_data.sql
     ```
  > **Lưu ý:** Backend đã bật `spring.jpa.hibernate.ddl-auto=update` và `DemoDataSeeder` (`app.seed.enabled=true`), nên ngay khi kết nối vào database `zenflow_yoga_v2` mới, Backend sẽ tự động đồng bộ đầy đủ bảng và khởi tạo dữ liệu mẫu + 7 tài khoản vai trò.

#### Bước 3: Cấu hình file môi trường `backend/.env`
Nếu chưa có file `backend/.env`, hãy copy từ file mẫu:
```powershell
Copy-Item .\backend\.env.example .\backend\.env
```
Mở file `backend/.env` và kiểm tra lại thông số kết nối PostgreSQL của máy bạn:
```properties
SERVER_PORT=8085
DB_HOST=localhost
DB_PORT=5432
DB_NAME=zenflow_yoga_v2
DB_USER=postgres
DB_PASSWORD=mat_khau_postgresql_cua_ban
```

#### Bước 4: Khởi chạy Backend Spring Boot (Cổng `8085`)
Mở **Terminal 1** tại thư mục gốc dự án:

- **Dùng script nhanh:**
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\run-backend.ps1
  ```
- **Hoặc chạy trực tiếp bằng Maven:**
  ```powershell
  cd backend
  mvn spring-boot:run
  ```
- **Hoặc đóng gói & chạy file JAR:**
  ```powershell
  cd backend
  mvn clean package -DskipTests
  java -jar target/zenflow-yoga-backend-3.0.0.jar
  ```

Sau khi màn hình hiện `Started YogaPlatformApplication`, kiểm tra tại:
- **Health Check API:** `http://localhost:8085/api/health`
- **Swagger UI (Tài liệu & Test API):** `http://localhost:8085/swagger-ui/index.html`

#### Bước 5: Khởi chạy Frontend ZenflowYOGA (Cổng `5500`)
Mở **Terminal 2** tại thư mục gốc dự án (giữ nguyên Terminal 1 đang chạy Backend):

- **Cách A — Dùng script tự động (hỗ trợ sẵn Node.js hoặc Python):**
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\run-frontend.ps1
  ```
- **Cách B — Dùng VS Code Live Server:**
  Chuột phải vào file `frontend/index.html` → chọn **Open with Live Server** (đảm bảo chạy ở cổng `5500`).
- **Cách C — Chạy lệnh trực tiếp bằng Python hoặc Node.js:**
  ```powershell
  cd frontend
  python -m http.server 5500
  # Hoặc nếu máy cài Node.js:
  npx --yes serve -l 5500 .
  ```

Truy cập giao diện Website tại: **`http://localhost:5500`**

---

### 2.3. Cách 2: Chạy nhanh Backend + PostgreSQL bằng Docker Compose

Nếu máy đã cài **Docker Desktop**, bạn không cần cài PostgreSQL hay Java thủ công cho phần Backend:

```powershell
docker compose up --build -d
```
- **Backend API:** `http://localhost:8085` | **Swagger UI:** `http://localhost:8085/swagger-ui/index.html`
- **PostgreSQL 16 (Docker):** `localhost:5435` (DB: `zenflow_yoga_v2` / User: `postgres` / Pass: `postgres`)
- Sau đó mở thêm **Frontend** ở cổng `5500` theo **Bước 5** ở trên để sử dụng trọn bộ giao diện web.

---

## 3. Tài khoản Demo theo 7 Vai trò Chuẩn SRS (`Mật khẩu chung: Yoga@123`)

| Vai trò | Email đăng nhập | Quyền hạn & Chức năng chính |
|---|---|---|
| `STUDENT` | `student@yogadaily.vn`<br>`student2@yogadaily.vn` | Đăng ký/đăng nhập, mua khóa Online, đăng ký & thanh toán Online gói lớp trực tiếp, nộp chứng từ, kích hoạt mã, học video, đánh giá khóa học, yêu cầu hủy gói & ẩn gói đã hủy |
| `INSTRUCTOR` | `instructor@yogadaily.vn` | Giảng viên / Huấn luyện viên — đăng tải bài viết Blog & upload file Ảnh/Video hướng dẫn |
| `CONSULTANT` | `consultant@yogadaily.vn` | Tiếp nhận, lọc & cập nhật trạng thái chăm sóc khách hàng tiềm năng (Lead / Tư vấn / 7 ngày Yoga), đăng bài Blog/Video |
| `CONTENT_EDITOR` | `editor@yogadaily.vn` | Quản trị nội dung CMS các trang tĩnh, quản lý bài viết Blog & tải lên file Video/Ảnh công khai (tách biệt khỏi quyền thanh toán) |
| `COURSE_MANAGER` | `coursemanager@yogadaily.vn` | Quản lý lớp trực tiếp, lịch khai giảng, khóa học Online, chương/bài học, sinh mã kích hoạt |
| `ACCOUNTANT` | `accountant@yogadaily.vn` | Đối soát & duyệt/từ chối chứng từ chuyển khoản, **phê duyệt yêu cầu hủy gói & hoàn tiền theo tỷ lệ buổi đã dùng**, hoàn tiền đơn hàng |
| `ADMIN` | `admin@yogadaily.vn` | Toàn quyền quản trị tài khoản, phân quyền 7 vai trò, duyệt hủy gói, báo cáo doanh thu & nhật ký hệ thống (`audit_logs`) |

---

## 4. Danh sách Giao diện Frontend (`http://localhost:5500`)

| Đường dẫn | Mô tả chức năng |
|---|---|
| `/index.html` | Trang chủ ZenflowYOGA, Hero Slider, Khóa miễn phí 7 ngày, Lớp nổi bật, Khóa Online & Form tư vấn |
| `/classes.html` | Lịch học & Danh sách gói lớp trực tiếp (sĩ số thực tế từ DB, đăng ký giữ chỗ & **Thanh toán Online** trực tiếp trong gói) |
| `/courses.html` | Danh mục Khóa học Online, áp mã giảm giá, thanh toán Online/Chuyển khoản, mở khóa tức thì & **Đánh giá sao từ dữ liệu học thực tế** |
| `/course-learn.html` | Phòng học Video có bảo vệ (Signed Token URL, tự động lưu tiến độ từng bài học) |
| `/blog.html` | Chuyên mục Kiến thức Yoga & Video hướng dẫn (phát trực tiếp HTML5 Video đã upload) |
| `/instructors.html` | Đội ngũ Huấn luyện viên & hồ sơ chuyên môn |
| `/about.html` | Giới thiệu trung tâm, Dịch vụ, Tuyển dụng & Liên hệ |
| `/auth.html` | Đăng nhập, Đăng ký học viên, Quên mật khẩu & Đặt lại mật khẩu |
| `/student.html` | Không gian Học viên: Khóa học của tôi (**Ẩn/Hiện gói đã hủy**, Yêu cầu hủy gói), Lịch lớp trực tiếp, Kích hoạt mã, Đơn hàng & Thanh toán ngay, Thông báo, Hồ sơ |
| `/admin.html` | Cổng Quản trị Nội bộ (tự động hiển thị module theo đúng phân quyền RBAC của từng vai trò) |

---

## 5. Tổng hợp Chức năng Backend & Nâng cấp Nghiệp vụ

1. **Core Backend, PostgreSQL, Health & Audit Log:** `GET /api/health`, `/swagger-ui/index.html`, `/v3/api-docs`, `GET /api/admin/audit-logs`.
2. **Auth & RBAC 7 vai trò (SRS `2.8`, `2.9`):** Đăng ký, đăng nhập (khóa tạm `423` sau 5 lần sai mật khẩu), đăng xuất (JWT Blacklist `revoked_tokens`), hồ sơ cá nhân, đổi/khôi phục mật khẩu, thông báo hệ thống.
3. **CMS, Blog & Upload Media Ảnh/Video (SRS `2.1`, `2.6`, `2.7`, `2.17`):** Quản lý nội dung trang chủ/giới thiệu/dịch vụ/tuyển dụng, kiểm soát xung đột `@Version`, API `POST /api/media/upload` cho phép tải file Ảnh (`≤ 10MB`) và Video (`≤ 100MB`, phát streaming `/uploads/**`).
4. **Lớp Trực tiếp, Sĩ số Thật & Thanh toán Gói Lớp (SRS `2.2`, `2.3`):** Quản lý lớp, lịch tập, HLV, voucher khuyến mãi; đăng ký & thanh toán Online trực tiếp trên lịch lớp (`POST /api/schedules/{id}/register`, `POST /api/schedules/{id}/pay`, `DELETE /api/schedules/{id}/register`, `GET /api/schedules/my`).
5. **Tư vấn, Khóa miễn phí 7 ngày, Liên hệ & Quản lý Lead (SRS `2.4`, `2.5`, `2.7`, `2.18`):** Chống gửi trùng trong 60 giây, phân loại & cập nhật trạng thái chăm sóc Lead.
6. **Khóa học Online LMS, Mở khóa Tự động & Đánh giá Thực tế (SRS `2.10`, `2.14`–`2.17`):** Quản lý chương/bài học, kích hoạt mã, phát video có bảo vệ, lưu tiến độ và đánh giá khóa học `GET/POST /api/courses/{id}/reviews` (chỉ mở khi học viên đã sở hữu gói và tham gia ít nhất 1 bài học).
7. **Đơn hàng, Đồng bộ Hủy Thanh toán & Hủy Gói Hoàn tiền theo Tỷ lệ (SRS `2.11`–`2.13`, `2.18`):**
   - Hủy đơn hàng tự động chuyển các giao dịch chờ sang `CANCELLED`.
   - Gửi yêu cầu hủy gói khi còn hiệu lực (`POST /api/enrollments/{id}/cancel-request`): tính tiền hoàn tự động theo số buổi/bài thực tế đã sử dụng (`0` buổi → hoàn `100%`; dùng một phần → trừ `đơn giá TB × số buổi đã dùng`; dùng hết → hoàn `0đ`), không tự hủy ngay mà chờ Kế toán/Admin phê duyệt (`PATCH /api/admin/cancellation-requests/{id}/approve`).

---

## 6. Kiểm thử Tự động (Automated Testing)

- **Chạy toàn bộ Integration Tests (JUnit 5 + H2 PostgreSQL Mode):**
  ```powershell
  cd backend
  mvn test
  ```
- **Kiểm thử với Postman:**
  1. Mở Postman → **Import** → chọn file `tests/postman/ZenFlow_Yoga_API.postman_collection.json`.
  2. Kiểm tra biến Collection `baseUrl` là `http://localhost:8085`.
  3. Bấm **Run Collection** để chạy kiểm thử tự động toàn bộ luồng nghiệp vụ.

---

## 7. Xử lý Lỗi Thường Gặp (Troubleshooting)

1. **Lỗi PowerShell `... cannot be loaded because running scripts is disabled on this system`:**
   - Chạy script kèm cờ `-ExecutionPolicy Bypass`:
     ```powershell
     powershell -ExecutionPolicy Bypass -File .\scripts\run-backend.ps1
     powershell -ExecutionPolicy Bypass -File .\scripts\run-frontend.ps1
     ```
2. **Lỗi kết nối PostgreSQL (`Connection refused` hoặc `password authentication failed`):**
   - Kiểm tra dịch vụ PostgreSQL đã chạy chưa và cập nhật đúng `DB_PORT`, `DB_USER`, `DB_PASSWORD` trong `backend/.env`.
3. **Lỗi cổng `8085` hoặc `5500` đã được sử dụng (`Port already in use`):**
   - Tìm và dừng tiến trình đang chiếm cổng trên PowerShell:
     ```powershell
     Get-NetTCPConnection -LocalPort 8085 -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force }
     ```
4. **Lỗi CORS khi mở trực tiếp file `.html` bằng đường dẫn `file:///`:**
   - Trình duyệt chặn ES Modules và CORS trên `file:///`. Luôn mở giao diện thông qua local server `http://localhost:5500` (Bước 5).
