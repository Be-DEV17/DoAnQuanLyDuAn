# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Hoàn Thiện 100% Chuẩn SRS v1.1)

Hệ thống REST API Backend hoàn chỉnh xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**, tổng cộng **69 API** và **23 bảng CSDL PostgreSQL** (toàn bộ API ngoài SRS đã được loại bỏ).

---

## 1. Đã thực hiện được gì ở Chức năng 7 (`feature/Kiet-tech-order-payment-report`) — Hoàn thiện 7/7 chức năng

Nhánh cuối cùng hoàn thiện trọn vẹn **Module Đặt mua Khóa học Online, Thanh toán Trực tuyến HMAC, Chuyển khoản/Tiền mặt & Xác nhận Thủ công Kế toán, Hoàn tiền, Báo cáo Tổng hợp Tách Doanh thu** (SRS `1.3.15`, `1.3.16`, `1.3.24`, `1.3.26`, `2.11`, `2.12`, `2.13`, `2.18`) cùng bộ **Postman Collection 70 requests** và **Tài liệu API + Hướng dẫn tích hợp Frontend**:

### 1.1. Các nghiệp vụ SRS đã hoàn thành ở Chức năng 7
- **Đặt mua khóa học Online (SRS `2.11`):**
  - Tạo đơn hàng `PENDING` với mã đơn duy nhất (`ORD-YYYYMMDD-XXXXXX`), lưu **snapshot giá gốc / giá khuyến mãi / giảm giá / số tiền cuối cùng** tại thời điểm đặt mua.
  - Chặn mua khóa ngừng bán (`DISCONTINUED`), khóa nháp (`DRAFT`), khóa chưa cấu hình giá (`contactForPrice`).
  - Phát hiện thay đổi giá trước khi xác nhận (`expectedPrice` lệch → `409 Conflict`), kiểm tra đơn `PENDING` đang tồn tại, chặn xem/hủy đơn chéo tài khoản (`403 Forbidden`).
- **Thanh toán khóa học (SRS `2.12`):**
  - Hỗ trợ `ONLINE_GATEWAY` (chữ ký **HMAC-SHA256**, callback idempotent chống cấp quyền trùng, gắn cờ `duplicateFlagged` cảnh báo kế toán nếu nhận callback/thanh toán lặp), `BANK_TRANSFER` (trả thông tin ngân hàng + nội dung chuyển khoản = mã đơn) và `CASH`.
  - Cho phép học viên nộp thông tin/biên lai chuyển khoản (`POST /api/payments/{id}/submit-proof`), **tuyệt đối không tự động cấp quyền học chỉ từ ảnh chụp màn hình**.
- **Xác nhận thanh toán thủ công & Hoàn tiền (`ACCOUNTANT` / `ADMIN` — SRS `2.13`, `1.4.1`):**
  - Tách quyền nghiêm ngặt: chặn `CONTENT_EDITOR`, `COURSE_MANAGER`, `STUDENT` (`403 Forbidden`).
  - Tìm kiếm đơn chờ xác nhận theo mã đơn, học viên, khoảng số tiền, khoảng thời gian.
  - Xác nhận thanh toán (`approve`) tự động kích hoạt quyền học, lưu `verifiedBy`, `verifiedAt`, `verificationNote`, ghi `audit_logs` và **chặn xác nhận lặp (`409 Conflict`)**.
  - Từ chối / yêu cầu bổ sung chứng từ (`reject`) gửi thông báo cho học viên; hỗ trợ hoàn tiền đơn hàng (`PATCH /api/admin/orders/{id}/refund`) đồng thời tự động thu hồi quyền học.
- **Báo cáo tổng hợp vận hành (SRS `1.3.26`, `2.18`):**
  - `GET /api/admin/reports/summary`: thống kê Lead theo loại/trạng thái/nguồn, học viên, đơn hàng, khóa học bán chạy, tiến độ học tập trung bình.
  - **Tách riêng hoàn toàn doanh thu đã xác nhận (`confirmedRevenue`) với đơn hủy (`cancelledOrdersAmount`) và đơn hoàn tiền (`refundedOrdersAmount`)**.

### 1.2. Danh sách API Chức năng 7

| Nhóm | Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|---|
| **Đơn hàng Học viên (SRS `2.11`)** | `POST` | `/api/orders` | Bearer | Tạo đơn đặt mua khóa Online (snapshot giá, áp voucher, check giá đổi `409`) |
| | `GET` | `/api/orders/my`, `/api/orders/{orderCode}` | Bearer | Xem danh sách & chi tiết đơn hàng của chính mình |
| | `PATCH` | `/api/orders/{orderCode}/cancel` | Bearer | Hủy đơn đang chờ thanh toán |
| **Thanh toán Học viên (SRS `2.12`)** | `POST` | `/api/payments/orders/{orderCode}/pay` | Bearer | Khởi tạo thanh toán `ONLINE_GATEWAY` / `BANK_TRANSFER` / `CASH` |
| | `POST` / `GET` | `/api/payments/gateway/callback`, `/return` | Public (HMAC) | Xử lý kết quả từ cổng thanh toán trực tuyến + cấp quyền tự động |
| | `POST` | `/api/payments/{paymentId}/submit-proof` | Bearer | Nộp chứng từ chuyển khoản chờ Kế toán đối soát |
| | `GET` | `/api/payments/my` | Bearer | Lịch sử giao dịch thanh toán của chính mình |
| **Xác nhận Thủ công & Hoàn tiền (SRS `2.13`, `2.18`)** | `GET` | `/api/admin/payments/pending`, `/api/admin/payments` | `ACCOUNTANT`, `ADMIN` | Tìm kiếm giao dịch chờ xác nhận / toàn bộ giao dịch |
| | `PATCH` | `/api/admin/payments/{id}/approve` | `ACCOUNTANT`, `ADMIN` | Xác nhận thanh toán thủ công & kích hoạt quyền học (chặn lặp `409`) |
| | `PATCH` | `/api/admin/payments/{id}/reject` | `ACCOUNTANT`, `ADMIN` | Từ chối hoặc yêu cầu bổ sung chứng từ |
| | `GET` / `PATCH` | `/api/admin/orders`, `/api/admin/orders/{id}/refund` | `ACCOUNTANT`, `ADMIN` | Tra cứu đơn hàng & xử lý hoàn tiền + thu hồi quyền học |
| **Báo cáo Tổng hợp (SRS `1.3.26`, `2.18`)** | `GET` | `/api/admin/reports/summary` | `ADMIN`, `ACCOUNTANT`, `COURSE_MANAGER`, `CONSULTANT` | Báo cáo Lead, Học viên, Đơn hàng, Doanh thu đã xác nhận tách riêng Hủy/Hoàn tiền & Tiến độ |

---

## 2. Tổng kết hoàn thành 7/7 Cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Trạng thái |
|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | **Hoàn thành (PR #1)** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | **Hoàn thành (PR #2)** |
| **3** | Website CMS, Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | **Hoàn thành (PR #3)** |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | **Hoàn thành (PR #4)** |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | **Hoàn thành (PR #5)** |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | **Hoàn thành (PR #6)** |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thủ công, Hoàn tiền, Báo cáo, Tài liệu API & Postman (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | **Hoàn thành (PR #7 — Nhánh hiện tại)** |

---

## 3. Tài liệu & Kiểm thử
- **Swagger UI:** `http://localhost:8085/swagger-ui/index.html`
- **Tài liệu API đầy đủ:** [`docs/03-design/api/API_DOCS.md`](docs/03-design/api/API_DOCS.md)
- **Hướng dẫn tích hợp Frontend:** [`docs/03-design/api/FRONTEND_INTEGRATION_GUIDE.md`](docs/03-design/api/FRONTEND_INTEGRATION_GUIDE.md)
- **Postman Collection (70 requests):** [`tests/postman/ZenFlow_Yoga_API.postman_collection.json`](tests/postman/ZenFlow_Yoga_API.postman_collection.json)
- **Script khởi tạo PostgreSQL local:** `powershell -ExecutionPolicy Bypass -File .\scripts\init-db.ps1`
- **Chạy Docker Compose:** `docker compose up --build -d`
- **Chạy kiểm thử Maven:** `cd backend && mvn clean package`
- **Lệnh khởi tạo CSDL lên PostgreSQL:** powershell -ExecutionPolicy Bypass -File d:\DoAnQuanLyDuAn\scripts\init-db.ps1
