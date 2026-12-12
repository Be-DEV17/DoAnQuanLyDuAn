# ZenflowYOGA Frontend (HTML5 / CSS3 / Vanilla ES6 Modules)

Giao diện Frontend chính thức của dự án **ZenflowYOGA**, giữ nguyên ngôn ngữ thẩm mỹ tinh tế (Sage Forest `#4A6B5D`, Warm Ivory `#FAF9F6`, font `Playfair Display` & `Be Vietnam Pro`) và tích hợp trực tiếp **100% thật** với **69 REST API Backend chuẩn SRS v1.1** (`http://localhost:8085`).

## Danh sách Trang
- `index.html` — Trang chủ (Hero slider, lớp trực tiếp nổi bật, khóa Online LMS, đăng ký khóa 7 ngày miễn phí, HLV, Blog/Video mới nhất)
- `classes.html` — Lịch học & Danh sách lớp trực tiếp (dạng thẻ + lịch khai giảng, bộ lọc, đăng ký tư vấn)
- `courses.html` — Danh mục & chi tiết Khóa học Online LMS + Drawer đặt mua, áp mã giảm giá & thanh toán (`ONLINE_GATEWAY` / `BANK_TRANSFER` / `CASH`)
- `course-learn.html` — Phòng học Video có bảo vệ (`signedVideoUrl` + `playbackToken` & lưu tiến độ bài học)
- `instructors.html` — Đội ngũ Huấn luyện viên & lịch giảng dạy
- `blog.html` — Blog Yoga & Thư viện Video công khai
- `about.html` — Giới thiệu CMS động, Dịch vụ, Tuyển dụng (nộp hồ sơ) & Liên hệ
- `auth.html` — Đăng nhập, Đăng ký học viên, Quên & Đặt lại mật khẩu
- `student.html` — Không gian Học viên (Khóa học của tôi, Nhập mã kích hoạt, Đơn hàng & Thanh toán, Thông báo, Hồ sơ)
- `admin.html` — Cổng Quản trị Nội bộ tự động phân tab theo 7 vai trò SRS (`CONSULTANT`, `CONTENT_EDITOR`, `COURSE_MANAGER`, `ACCOUNTANT`, `ADMIN`) + Xuất báo cáo CSV

## Cách chạy Local
1. Khởi chạy Backend Spring Boot tại `http://localhost:8085` (đã kết nối PostgreSQL `zenflow_yoga_v2`):
   ```powershell
   cd d:\DoAnQuanLyDuAn\backend
   mvn spring-boot:run
   ```
2. Khởi chạy static server cho thư mục `frontend` (tránh mở trực tiếp bằng `file://` vì trình duyệt chặn ES Modules):
   ```powershell
   npx serve d:\DoAnQuanLyDuAn\frontend -l 5500
   ```
   Hoặc dùng VS Code extension **Live Server** mở `frontend/index.html`.
3. Truy cập `http://localhost:5500`.
