# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**.

---

## 1. Đã thực hiện được gì ở Chức năng 5 (`feature/Kiet-tech-lead-contact`)

Nhánh hiện tại hoàn thiện trọn vẹn **Module Tiếp nhận Khách hàng Tiềm năng — Đăng ký Tư vấn, Khóa học Miễn phí 7 ngày, Yêu cầu Liên hệ, Ứng tuyển Tuyển dụng & Quản lý Chăm sóc Lead** (SRS `1.3.6`, `1.3.9`, `1.3.10`, `1.3.21`, `2.4`, `2.5`, `2.7`, `2.18`) trên nền Chức năng 1–4:

### 1.1. Các nghiệp vụ SRS đã hoàn thành
- **Đăng ký tư vấn khóa học (SRS `2.4`):** kiểm tra trường bắt buộc (`fullName`, `interest`, tối thiểu `email` hoặc `phone`), kiểm tra định dạng SĐT/email, yêu cầu đồng ý chính sách dữ liệu, **chống spam gửi trùng liên tục (`429 Too Many Requests`)**, lưu nguồn đăng ký (`source`) và gửi thông báo tự động cho bộ phận `CONSULTANT`.
- **Đăng ký nhận khóa học miễn phí 7 ngày (SRS `2.5`):** chống đăng ký trùng email/SĐT (`409 Conflict`), gửi email hướng dẫn chuỗi 7 video (ghi log vào `email_logs`; nếu dịch vụ email lỗi sẽ lưu trạng thái `PENDING_RETRY` để nhân viên xử lý).
- **Gửi yêu cầu liên hệ (SRS `2.7`) & Ứng tuyển tuyển dụng (SRS `1.3.9`):** validate dữ liệu, chống spam, lưu yêu cầu để nhân viên tiếp nhận phản hồi.
- **Quản lý & Chăm sóc Lead (SRS `2.18` & `1.4.1`):**
  - Tách quyền nghiêm ngặt: chỉ `CONSULTANT` và `ADMIN` được truy cập (`STUDENT`, `ACCOUNTANT`, `CONTENT_EDITOR` bị chặn `403 Forbidden`).
  - Tìm kiếm / lọc Lead theo loại (`CONSULTATION` / `FREE_7_DAYS` / `CONTACT` / `RECRUITMENT`), trạng thái (`NEW` / `CONTACTED` / `QUALIFIED` / `CONVERTED` / `CLOSED`), nguồn đăng ký, khoảng ngày và từ khóa.
  - Cập nhật trạng thái chăm sóc, phân công nhân viên, ghi chú liên hệ và tự động ghi nhật ký `audit_logs`.

### 1.2. Danh sách API Chức năng 5

| Nhóm | Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|---|
| **Form Công khai (SRS `2.4`, `2.5`, `2.7`, `1.3.9`)** | `POST` | `/api/leads/consultation` | Public | Gửi đăng ký tư vấn (validate, chống spam `429`, báo Consultant) |
| | `POST` | `/api/free-courses/7-days/register` | Public | Đăng ký nhận khóa miễn phí 7 ngày (chống trùng `409`, gửi email 7 video) |
| | `POST` | `/api/contacts` | Public | Gửi yêu cầu liên hệ trung tâm |
| | `POST` | `/api/recruitment/apply` | Public | Gửi hồ sơ ứng tuyển vị trí tuyển dụng |
| **Quản lý Lead (SRS `2.18`)** | `GET` | `/api/admin/leads` | `CONSULTANT`, `ADMIN` | Lọc & tra cứu Lead theo `leadType`, `status`, `source`, `fromDate`, `toDate`, `keyword` |
| | `PATCH` | `/api/admin/leads/{id}` | `CONSULTANT`, `ADMIN` | Cập nhật trạng thái chăm sóc, phân công, ghi chú & trạng thái gửi email (+ Audit Log) |

---

## 2. Lộ trình tổng thể 7 cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Trạng thái |
|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | **Đã push PR #1** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | **Đã push PR #2** |
| **3** | Website CMS, Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | **Đã push PR #3** |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | **Đã push PR #4** |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | **Hoàn thành (Nhánh hiện tại)** |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | Chờ push |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thanh toán Thủ công, Hoàn tiền & Báo cáo (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | Chờ push |

---

## 3. Chạy & Kiểm thử
```powershell
cd backend
mvn clean package
```
