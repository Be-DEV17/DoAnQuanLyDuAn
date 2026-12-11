# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**.

---

## 1. Đã thực hiện được gì ở Chức năng 6 (`feature/Kiet-tech-course-management`)

Nhánh hiện tại hoàn thiện trọn vẹn **Module Nền tảng Khóa học Yoga Online (LMS) — Danh mục & Chi tiết Khóa học, Chương/Bài học, Mã kích hoạt, Quyền học, Phát Video có bảo vệ token & Theo dõi Tiến độ học tập** (SRS `1.3.11`, `1.3.12`, `1.3.17`–`1.3.20`, `1.3.23`, `2.10`, `2.14`–`2.17`) trên nền Chức năng 1–5:

### 1.1. Các nghiệp vụ SRS đã hoàn thành
- **Danh mục & Chi tiết Khóa học Online (SRS `2.10`):**
  - Lọc theo danh mục (`YOGA_CO_BAN`, `TRI_LIEU_PHUC_HOI`, `GIAM_CAN`, `DAO_TAO_HLV`) và từ khóa; ẩn hoàn toàn bản nháp `DRAFT`, đánh dấu `purchasable = false` cho khóa ngừng bán (`DISCONTINUED`) và hiển thị `"Liên hệ"` nếu chưa cấu hình học phí.
  - Chi tiết khóa học trả video giới thiệu, giá bán/giá khuyến mãi, thời hạn truy cập (`LIFETIME` hoặc `FIXED_DAYS`) và mục lục chương/bài học **nhưng tuyệt đối không để lộ URL video bài học trả phí**.
- **Kích hoạt & Cấp quyền học (SRS `2.14`):** kích hoạt bằng mã kích hoạt (`POST /api/enrollments/activate-code`), kiểm tra mã hết hạn/hết lượt/không hợp lệ, chống cấp quyền trùng (`409`), tự tính hạn sử dụng và gửi thông báo + email.
- **Khóa học đã đăng ký (SRS `2.15`):** chỉ trả danh sách khóa học thuộc tài khoản đang đăng nhập (`GET /api/enrollments/my`), tự kiểm tra trạng thái `ACTIVE` / `EXPIRED` / `REVOKED`.
- **Học bài, Phát Video có bảo vệ & Tiến độ học tập (SRS `2.16`, `1.3.20`):**
  - Kiểm tra quyền học hợp lệ trước khi xem mục lục học tập (`/api/courses/{id}/curriculum`) hoặc phát bài học trả phí (`/api/lessons/{id}/play` -> người chưa mua bị chặn `403 Forbidden`).
  - Sinh **HMAC-SHA256 Signed Playback URL & Token có thời hạn** (`signedVideoUrl`, `playbackToken`, `tokenExpiresAt`) chống chia sẻ trực tiếp đường dẫn gốc.
  - Trả `503 Service Unavailable` kèm thông báo rõ ràng khi video bài học ở trạng thái `UNAVAILABLE` / bảo trì.
  - Ghi nhận số giây đã xem, trạng thái hoàn thành bài học và tự động cập nhật `%` hoàn thành toàn khóa.
- **Quản trị Khóa học, Chương, Bài học, Mã kích hoạt & Quyền học (SRS `2.17` & `1.4.1`):** tách quyền chặt cho `COURSE_MANAGER` / `ADMIN` (chặn `ACCOUNTANT` & `CONTENT_EDITOR` sửa khóa học trả `403`), hỗ trợ `@Version` chống ghi đè đồng thời (`409 Conflict`) và ghi `audit_logs`.

### 1.2. Danh sách API Chức năng 6

| Nhóm | Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|---|
| **Khóa học Online Công khai (SRS `2.10`)** | `GET` | `/api/courses` | Public | Danh mục khóa học Online (lọc `category`, `keyword`; ẩn `DRAFT`) |
| | `GET` | `/api/courses/{idOrSlug}` | Public | Chi tiết khóa học & mục lục (không lộ URL video trả phí) |
| **Kích hoạt, Quyền học & Video LMS (SRS `2.14`–`2.16`)** | `POST` | `/api/enrollments/activate-code` | Bearer | Kích hoạt quyền học bằng mã kích hoạt |
| | `GET` | `/api/enrollments/my` | Bearer | Danh sách khóa học đã đăng ký của chính mình |
| | `GET` | `/api/courses/{courseId}/curriculum` | Bearer (Enrolled) | Cấu trúc chương/bài học & tiến độ từng bài |
| | `GET` | `/api/lessons/{lessonId}/play` | Bearer (Enrolled / Preview) | Trả `signedVideoUrl` + `playbackToken` có thời hạn (`403` nếu chưa mua, `503` nếu video bảo trì) |
| | `POST` | `/api/lessons/{lessonId}/progress` | Bearer (Enrolled) | Ghi nhận tiến độ xem & cập nhật `%` hoàn thành khóa |
| **Quản trị Đào tạo (SRS `2.17`)** | `GET/POST/PUT/PATCH` | `/api/admin/courses/**` | `COURSE_MANAGER`, `ADMIN` | CRUD khóa học Online + đổi trạng thái + `@Version` + Audit Log |
| | `POST/PUT` | `/api/admin/courses/{id}/modules`, `/api/admin/modules/{id}/lessons`, `/api/admin/lessons/{id}` | `COURSE_MANAGER`, `ADMIN` | Quản lý chương & bài giảng video (+ `@Version` + Audit Log) |
| | `GET/POST` | `/api/admin/activation-codes` | `COURSE_MANAGER`, `ACCOUNTANT`, `ADMIN` | Tạo & tra cứu mã kích hoạt |
| | `GET/PATCH` | `/api/admin/enrollments`, `/api/admin/enrollments/{id}/revoke` | `COURSE_MANAGER`, `ACCOUNTANT`, `ADMIN` | Tra cứu & thu hồi quyền học (+ Audit Log) |

---

## 2. Lộ trình tổng thể 7 cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Trạng thái |
|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | **Đã push PR #1** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | **Đã push PR #2** |
| **3** | Website CMS, Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | **Đã push PR #3** |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | **Đã push PR #4** |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | **Đã push PR #5** |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | **Hoàn thành (Nhánh hiện tại)** |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thanh toán Thủ công, Hoàn tiền & Báo cáo (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | Chờ push |

---

## 3. Chạy & Kiểm thử
```powershell
cd backend
mvn clean package
```
