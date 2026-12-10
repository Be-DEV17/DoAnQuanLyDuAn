# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**.

---

## 1. Đã thực hiện được gì ở Chức năng 3 (`feature/Kiet-tech-cms-blog`)

Nhánh hiện tại hoàn thiện trọn vẹn **Module Website Thương hiệu CMS, Giới thiệu, Dịch vụ, Tuyển dụng, Thông tin liên hệ & Blog/Thư viện Video Công khai + Quản trị Nội dung** (SRS `1.3.1`, `1.3.5`, `1.3.7`, `1.3.9`, `1.3.22`, `2.1`, `2.6`, `2.7`, `2.17`) trên nền Chức năng 1 & 2:

### 1.1. Các nghiệp vụ SRS đã hoàn thành
- **Trang chủ & Thông tin giới thiệu thương hiệu (SRS `2.1`):** cung cấp dữ liệu trang chủ, giới thiệu thương hiệu, tầm nhìn/sứ mệnh, dịch vụ Yoga (`1.3.5`), tuyển dụng (`1.3.9`) và thông tin liên hệ chính thức (`2.7`). **Chỉ trả nội dung đã xuất bản (`PUBLISHED`) — bản nháp (`DRAFT`) hoặc ẩn (`HIDDEN`) trả `404`.**
- **Blog, Tin tức & Thư viện Video công khai (SRS `2.6`):** hỗ trợ lọc theo chuyên mục (`BLOG_YOGA`, `NGHE_THUAT_SONG`, `SUC_KHOE_CONG_DONG`, `VIDEO_PUBLIC`, `NEWS`), tìm theo từ khóa, xem chi tiết theo `slug` hoặc `id`, hỗ trợ `fallbackVideoUrl`.
- **Quản trị Nội dung & Blog (SRS `2.17` & `1.4.1`):**
  - Chỉ `CONTENT_EDITOR` và `ADMIN` được thao tác (`ACCOUNTANT`, `STUDENT` bị chặn `403 Forbidden`).
  - Hỗ trợ quy trình lưu nháp (`DRAFT`) → xuất bản (`PUBLISHED`) → ẩn (`HIDDEN`).
  - **Chống ghi đè đồng thời (`@Version`):** nếu hai biên tập viên sửa cùng 1 trang/bài viết, bản gửi kèm `version` cũ nhận **`409 Conflict`** yêu cầu tải lại.
  - Mọi thao tác tạo/sửa/đổi trạng thái/ẩn đều tự động ghi nhật ký vào `audit_logs`.

### 1.2. Danh sách API Chức năng 3

| Nhóm | Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|---|
| **Website Công khai (SRS `2.1`, `2.7`)** | `GET` | `/api/site/home` | Public | Dữ liệu trang chủ (chỉ bản `PUBLISHED`) |
| | `GET` | `/api/site/pages` | Public | Danh sách trang công khai (lọc `sectionType`) |
| | `GET` | `/api/site/pages/{pageKey}` | Public | Chi tiết trang công khai (`DRAFT` trả `404`) |
| | `GET` | `/api/site/services` | Public | Danh sách dịch vụ Yoga (`1.3.5`) |
| | `GET` | `/api/site/recruitment` | Public | Danh sách vị trí tuyển dụng (`1.3.9`) |
| | `GET` | `/api/site/contact-info` | Public | Hotline, địa chỉ, email chính thức (`2.7`) |
| **Blog & Video Công khai (SRS `2.6`)** | `GET` | `/api/posts` | Public | Danh sách Blog/Video đã xuất bản (lọc `category`, `keyword`) |
| | `GET` | `/api/posts/{slugOrId}` | Public | Chi tiết bài viết/video (`DRAFT`/`HIDDEN` trả `404`) |
| **Quản trị CMS & Blog (SRS `2.17`)** | `GET` / `POST` / `PUT` / `PATCH` | `/api/admin/site-contents/**` | `CONTENT_EDITOR`, `ADMIN` | CRUD trang nội dung + đổi trạng thái + `@Version` + Audit Log |
| | `GET` / `POST` / `PUT` / `PATCH` / `DELETE` | `/api/admin/posts/**` | `CONTENT_EDITOR`, `ADMIN` | CRUD bài viết Blog/Video + xuất bản/ẩn + `@Version` + Audit Log |

---

## 2. Lộ trình tổng thể 7 cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Trạng thái |
|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | **Đã push PR #1** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | **Đã push PR #2** |
| **3** | Website CMS, Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | **Hoàn thành (Nhánh hiện tại)** |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | Chờ push |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | Chờ push |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | Chờ push |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thanh toán Thủ công, Hoàn tiền & Báo cáo (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | Chờ push |

---

## 3. Chạy & Kiểm thử
```powershell
cd backend
mvn clean package
```
- Tài khoản Demo (Mật khẩu chung: `Yoga@123`): `admin@yogadaily.vn`, `editor@yogadaily.vn`, `accountant@yogadaily.vn`, `consultant@yogadaily.vn`, `student@yogadaily.vn`.
