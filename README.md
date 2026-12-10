# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**.

---

## 1. Công nghệ & Kiến trúc

| Thành phần | Công nghệ / Phiên bản | Vị trí |
|---|---|---|
| **Backend** | Java 17 · Spring Boot 3.3.5 · Spring Web · Spring Security (JWT) · Spring Data JPA · Maven | [`backend/`](backend/) |
| **Database** | PostgreSQL 16 (23 bảng chuẩn hóa SRS v1.1) + H2 PostgreSQL-mode (cho test/demo) | [`database/`](database/) |
| **Tài liệu API** | Springdoc OpenAPI 3 / Swagger UI (`/swagger-ui.html`, `/v3/api-docs`) | `OpenApiConfig.java` |
| **Triển khai** | Docker Multi-stage Build + Docker Compose (`postgres:16-alpine` + `temurin:17-jre-alpine`) | [`docker-compose.yml`](docker-compose.yml) |
| **Bảo mật & Logging** | JWT Bearer · Revoked Token Blacklist · BCrypt · Khóa tạm đăng nhập sai · 7 vai trò RBAC · `AuditLogService` | `security/`, `modules/auth/`, `modules/audit/` |

---

## 2. Đã thực hiện được gì ở Chức năng 2 (`feature/Kiet-tech-auth-rbac`)

Nhánh hiện tại xây dựng trọn vẹn **Module Xác thực Học viên & Phân quyền 7 vai trò RBAC + Quản lý Tài khoản + Thông báo & Nhật ký Email** (SRS `2.8`, `2.9`, `1.3.13`, `1.3.14`, `1.3.21`, `1.3.27`, `1.4.1`) trên nền Chức năng 1:

### 2.1. Các nghiệp vụ SRS đã hoàn thành
- **Đăng ký tài khoản học viên Online (SRS `2.8`):** validate đầy đủ trường bắt buộc, chống trùng email (`409 Conflict`), mã hóa mật khẩu bằng BCrypt (không lưu plain text), tự gán vai trò `STUDENT`.
- **Đăng nhập, Đăng xuất & Bảo vệ tài khoản (SRS `2.9`):**
  - Sai email hoặc sai mật khẩu trả chung thông báo lỗi `401 Unauthorized` (không tiết lộ tài khoản có tồn tại hay không).
  - Kiểm tra tài khoản bị khóa (`LOCKED` -> `403 Forbidden`).
  - **Giới hạn thử sai mật khẩu:** nhập sai 5 lần liên tiếp tự động khóa tạm thời 15 phút (`423 Locked`), tự reset khi đăng nhập đúng hoặc khôi phục mật khẩu.
  - **Đăng xuất an toàn:** thu hồi JWT vào bảng `revoked_tokens` (gọi lại bằng token cũ bị `401` ngay lập tức).
- **Hồ sơ cá nhân & Khôi phục mật khẩu (SRS `1.3.14`):** xem/sửa hồ sơ, đổi mật khẩu, quên mật khẩu (tạo mã hiệu lực 15 phút + ghi log email `PASSWORD_RESET`), đặt lại mật khẩu.
- **Phân quyền 7 vai trò chuẩn SRS (SRS `1.2.2`, `1.4.1`, `1.3.27`):** `STUDENT`, `INSTRUCTOR`, `CONSULTANT`, `CONTENT_EDITOR`, `COURSE_MANAGER`, `ACCOUNTANT`, `ADMIN` (tự khởi tạo bởi `AuthDataSeeder` kèm 8 tài khoản demo mật khẩu `Yoga@123`).
- **Quản trị tài khoản & Nhật ký (SRS `1.3.21`, `1.3.27`):** `ADMIN` tạo/sửa/đổi vai trò/khóa tài khoản (mọi thao tác ghi vào `audit_logs`); `CONSULTANT`/`COURSE_MANAGER`/`ACCOUNTANT`/`ADMIN` tra cứu danh sách học viên (`/api/admin/users/students`).
- **Thông báo & Nhật ký Email (`modules/notifications/`):** xem/đánh dấu đã đọc thông báo cá nhân, tra cứu nhật ký email đã gửi.

### 2.2. Danh sách API đã hoạt động trên nhánh Chức năng 2

| Nhóm | Method | Endpoint | Quyền truy cập | Mô tả |
|---|---|---|---|---|
| **Hệ thống & Audit (CN 1)** | `GET` | `/api/health` | Public | Kiểm tra trạng thái Backend & kết nối DB |
| | `GET` | `/swagger-ui.html`, `/v3/api-docs` | Public | Tài liệu Swagger / OpenAPI 3 |
| | `GET` | `/api/admin/audit-logs` | `ADMIN` | Tra cứu nhật ký thao tác hệ thống |
| **Xác thực (SRS `2.8`, `2.9`)** | `POST` | `/api/auth/register` | Public | Đăng ký tài khoản học viên (`STUDENT`), chống trùng email `409` |
| | `POST` | `/api/auth/login` | Public | Đăng nhập JWT (lỗi chung `401`, khóa tạm `423` sau 5 lần sai) |
| | `POST` | `/api/auth/logout` | Bearer | Đăng xuất & hủy phiên JWT vào `revoked_tokens` |
| | `GET` / `PUT` | `/api/auth/me` | Bearer | Xem / cập nhật hồ sơ tài khoản hiện tại |
| | `POST` | `/api/auth/change-password` | Bearer | Đổi mật khẩu tài khoản |
| | `POST` | `/api/auth/forgot-password` | Public | Tạo mã khôi phục mật khẩu (15 phút) & gửi/ghi log email |
| | `POST` | `/api/auth/reset-password` | Public | Đặt lại mật khẩu mới bằng mã khôi phục |
| **Quản trị User & RBAC (SRS `1.3.21`, `1.3.27`)** | `GET` | `/api/admin/users` | `ADMIN` | Tra cứu danh sách tài khoản (lọc `role`, `keyword`) |
| | `GET` | `/api/admin/users/students` | `ADMIN`, `CONSULTANT`, `COURSE_MANAGER`, `ACCOUNTANT` | Tra cứu danh sách học viên |
| | `GET` | `/api/admin/users/roles` | `ADMIN` | Danh sách 7 vai trò SRS và quyền chi tiết |
| | `POST` | `/api/admin/users` | `ADMIN` | Tạo tài khoản nội bộ/học viên theo vai trò SRS (+ Audit Log) |
| | `PATCH` | `/api/admin/users/{id}` | `ADMIN` | Cập nhật thông tin, vai trò, khóa/mở khóa (+ Audit Log) |
| | `DELETE` | `/api/admin/users/{id}` | `ADMIN` | Khóa mềm tài khoản (+ Audit Log) |
| **Thông báo & Email** | `GET` | `/api/notifications/my` | Bearer | Danh sách thông báo cá nhân & số chưa đọc |
| | `PATCH` | `/api/notifications/{id}/read` | Bearer | Đánh dấu 1 thông báo đã đọc |
| | `PATCH` | `/api/notifications/read-all` | Bearer | Đánh dấu đã đọc tất cả thông báo |
| | `GET` | `/api/notifications/emails` | `ADMIN`, `CONSULTANT`, `ACCOUNTANT` | Xem nhật ký email đã gửi |

### 2.3. Tài khoản Demo 7 vai trò SRS (Mật khẩu chung: `Yoga@123`)
- `admin@yogadaily.vn` (`ADMIN`) · `accountant@yogadaily.vn` (`ACCOUNTANT`) · `editor@yogadaily.vn` (`CONTENT_EDITOR`)
- `coursemanager@yogadaily.vn` (`COURSE_MANAGER`) · `consultant@yogadaily.vn` (`CONSULTANT`) · `instructor@yogadaily.vn` (`INSTRUCTOR`)
- `student@yogadaily.vn` (`STUDENT`) · `student2@yogadaily.vn` (`STUDENT`)

---

## 3. Lộ trình tổng thể 7 cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Trạng thái |
|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | **Đã push PR #1** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | **Hoàn thành (Nhánh hiện tại)** |
| **3** | Website CMS, Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | Chờ push |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | Chờ push |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | Chờ push |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | Chờ push |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thanh toán Thủ công, Hoàn tiền & Báo cáo (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | Chờ push |

---

## 4. Chạy & Kiểm thử
```powershell
cd backend
mvn clean package
```
- Chạy profile `demo` (H2 trong RAM): `mvn spring-boot:run -Dspring-boot.run.profiles=demo`
- Chạy với Docker Compose: `docker compose up --build -d` (Backend: `http://localhost:8085`, Swagger: `http://localhost:8085/swagger-ui/index.html`)
