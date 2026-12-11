# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**.

---

## 1. Đã thực hiện được gì ở Chức năng 4 (`feature/Kiet-tech-class-schedule`)

Nhánh hiện tại hoàn thiện trọn vẹn **Module Lớp Yoga trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ Huấn luyện viên & Chương trình Ưu đãi / Voucher** (SRS `1.3.2`, `1.3.3`, `1.3.4`, `1.3.8`, `1.3.25`, `2.2`, `2.3`, `2.17`) trên nền Chức năng 1–3:

### 1.1. Các nghiệp vụ SRS đã hoàn thành
- **Đội ngũ Huấn luyện viên (SRS `1.3.2`):** hiển thị thông tin, chức danh, cấp độ HLV (`MASTER`, `SENIOR_TRAINER`, `CERTIFIED_INSTRUCTOR`), chuyên môn và số năm kinh nghiệm.
- **Danh sách & chi tiết Lớp học Yoga trực tiếp (SRS `2.2`):**
  - Lọc theo danh mục (`YOGA_CO_BAN`, `TRI_LIEU`, `CHUYEN_DE`, `DAO_TAO_HLV`...), trình độ, HLV, từ khóa và hỗ trợ phân trang (`/api/classes/paged`).
  - **Không lộ bản nháp `DRAFT`** (`404 Not Found`), hiển thị trạng thái **ngừng tuyển sinh** (`CLOSED_ENROLLMENT`, `acceptingEnrollment = false`), và tự động hiển thị **`"Liên hệ"`** (`priceDisplay`) khi chưa cấu hình học phí.
- **Lịch tập / Lịch khai giảng (SRS `2.3`):** lọc theo khoảng ngày, lớp học và cơ sở/địa điểm; tự động tính số chỗ trống (`availableSlots`) và trạng thái (`OPEN`, `FULL`, `EXPIRED`, `CANCELLED`).
- **Ưu đãi & Mã giảm giá / Voucher (SRS `1.3.8`, `1.3.25`):** xem chương trình đang hiệu lực và kiểm tra tính toán giảm giá (`PERCENT` / `FIXED`, giá trị đơn tối thiểu, giới hạn lượt dùng, giới hạn theo khóa học).
- **Quản trị Lớp, Lịch, HLV & Ưu đãi (SRS `2.17` & `1.4.1`):** tách quyền nghiêm ngặt cho `COURSE_MANAGER` / `ADMIN` (chặn `ACCOUNTANT` và `STUDENT` `403`), hỗ trợ `@Version` chống ghi đè đồng thời (`409 Conflict`) và ghi `audit_logs`.

### 1.2. Danh sách API Chức năng 4

| Nhóm | Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|---|
| **HLV & Lớp trực tiếp (SRS `1.3.2`, `2.2`)** | `GET` | `/api/instructors` | Public | Danh sách đội ngũ HLV đang hoạt động |
| | `GET` | `/api/classes` | Public | Danh sách lớp trực tiếp công khai (ẩn `DRAFT`, hiện `"Liên hệ"` / ngừng tuyển sinh) |
| | `GET` | `/api/classes/paged` | Public | Danh sách lớp trực tiếp có phân trang |
| | `GET` | `/api/classes/{id}` | Public | Chi tiết lớp trực tiếp (`DRAFT` trả `404`) |
| **Lịch tập (SRS `2.3`)** | `GET` | `/api/schedules` | Public | Lịch tập / lịch khai giảng theo ngày, lớp, địa điểm |
| **Ưu đãi / Voucher (SRS `1.3.8`, `1.3.25`)** | `GET` | `/api/promotions/active` | Public | Danh sách chương trình ưu đãi đang hiệu lực |
| | `GET` | `/api/promotions/preview` | Public | Kiểm tra áp mã giảm giá (`code`, `amount`, `courseId`) |
| **Quản trị (SRS `2.17`)** | `GET/POST/PUT` | `/api/admin/instructors/**` | `CONTENT_EDITOR`, `COURSE_MANAGER`, `ADMIN` | Quản lý hồ sơ HLV (+ `@Version` + Audit Log) |
| | `GET/POST/PUT/DELETE` | `/api/admin/classes/**` | `COURSE_MANAGER`, `ADMIN` | CRUD lớp trực tiếp & đóng tuyển sinh (+ `@Version` + Audit Log) |
| | `GET/POST/PUT/DELETE` | `/api/admin/schedules/**` | `COURSE_MANAGER`, `ADMIN` | CRUD lịch tập & hủy lịch (+ `@Version` + Audit Log) |
| | `GET/POST/PUT/DELETE` | `/api/admin/promotions/**` | `COURSE_MANAGER`, `ADMIN` | CRUD mã khuyến mãi / voucher (+ Audit Log) |

---

## 2. Lộ trình tổng thể 7 cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Trạng thái |
|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | **Đã push PR #1** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | **Đã push PR #2** |
| **3** | Website CMS, Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | **Đã push PR #3** |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | **Hoàn thành (Nhánh hiện tại)** |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | Chờ push |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | Chờ push |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thanh toán Thủ công, Hoàn tiền & Báo cáo (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | Chờ push |

---

## 3. Chạy & Kiểm thử
```powershell
cd backend
mvn clean package
```
