# Tài liệu REST API — Hệ thống Yoga Platform (Chuẩn SRS v1.1)

- **Base URL (Docker Live):** `http://localhost:8085`
- **Swagger UI:** `http://localhost:8085/swagger-ui/index.html`
- **OpenAPI JSON:** `http://localhost:8085/v3/api-docs`
- **Postman Collection:** [ZenFlow_Yoga_API.postman_collection.json](file:///d:/DoAnQuanLyDuAn/tests/postman/ZenFlow_Yoga_API.postman_collection.json)
- **Phạm vi:** 100% xây dựng theo **SRS v1.1 Phần 1 & Phần 2 (`2.1` – `2.18`)**. Toàn bộ API ngoài SRS (Chatbot AI, Gói hội viên, Giỏ hàng, Yêu thích, Đặt chỗ lớp trực tiếp, Import/Export Excel) đã được xóa bỏ hoàn toàn.

---

## 1. 7 Vai trò chuẩn SRS (`1.2.2` & `1.4.1`) & Tài khoản Demo

Tất cả tài khoản demo dùng chung mật khẩu **`Yoga@123`**:

| Vai trò (`role`) | Email đăng nhập | Phạm vi quyền theo SRS |
|---|---|---|
| `STUDENT` | `student@yogadaily.vn`, `student2@yogadaily.vn` | Đăng ký/đăng nhập, đặt mua khóa Online, thanh toán/gửi chứng từ, kích hoạt mã, xem khóa đã đăng ký, phát video & lưu tiến độ |
| `INSTRUCTOR` | `instructor@yogadaily.vn` | Giảng viên / Huấn luyện viên |
| `CONSULTANT` | `consultant@yogadaily.vn` | Xem & cập nhật trạng thái chăm sóc Lead/Tư vấn/Liên hệ, xem danh sách học viên & báo cáo |
| `CONTENT_EDITOR` | `editor@yogadaily.vn` | Quản lý nội dung website (`site_contents`), Blog & Video công khai (`blog_posts`) — **KHÔNG được duyệt thanh toán hay sửa khóa Online** |
| `COURSE_MANAGER` | `coursemanager@yogadaily.vn` | Quản lý lớp trực tiếp, lịch tập, khóa học Online, chương/bài học, mã kích hoạt & quyền học — **KHÔNG được duyệt thanh toán** |
| `ACCOUNTANT` | `accountant@yogadaily.vn` | Xem & xác nhận/từ chối thanh toán thủ công, tra cứu đơn hàng, xử lý hoàn tiền & xem báo cáo — **KHÔNG được sửa CMS hay khóa học** |
| `ADMIN` | `admin@yogadaily.vn` | Toàn quyền quản trị tài khoản, phân quyền 7 vai trò, báo cáo tổng hợp & nhật ký thao tác (`audit_logs`) |

---

## 2. Danh mục Endpoint theo từng Nghiệp vụ SRS (`2.1` – `2.18`)

### A. Website thương hiệu, CMS & Blog công khai (`2.1`, `2.6`, `2.7`)
| Method | Endpoint | Auth | Mô tả SRS |
|---|---|---|---|
| `GET` | `/api/health` | Public | Kiểm tra trạng thái backend & PostgreSQL |
| `GET` | `/api/site/home` | Public | Trang chủ (chỉ trả dữ liệu `PUBLISHED`, không lộ `DRAFT`) (`2.1`) |
| `GET` | `/api/site/pages` | Public | Danh sách trang theo `sectionType` (`ABOUT`, `VISION_MISSION`, `SERVICE`, `RECRUITMENT`...) |
| `GET` | `/api/site/pages/{pageKey}` | Public | Chi tiết trang công khai (trả `404` nếu đang `DRAFT`) |
| `GET` | `/api/site/services` | Public | Danh sách dịch vụ Yoga (`1.3.5`) |
| `GET` | `/api/site/recruitment` | Public | Danh sách tuyển dụng (`1.3.9`) |
| `GET` | `/api/site/contact-info` | Public | Thông tin hotline/địa chỉ/email chính thức (`2.7`) |
| `GET` | `/api/posts` | Public | Danh sách Blog, tin tức & video công khai (lọc `category`, `keyword`) (`2.6`) |
| `GET` | `/api/posts/{slugOrId}` | Public | Chi tiết bài viết/video (trả `404` nếu `DRAFT`/`HIDDEN`) (`2.6`) |

### B. Lớp Yoga trực tiếp, Lịch tập, HLV & Ưu đãi (`2.2`, `2.3`, `1.3.2`, `1.3.8`)
| Method | Endpoint | Auth | Mô tả SRS |
|---|---|---|---|
| `GET` | `/api/instructors` | Public | Đội ngũ HLV & cấp độ HLV (`1.3.2`) |
| `GET` | `/api/classes` | Public | Lớp trực tiếp công khai (ẩn `DRAFT`, hiện `"Liên hệ"` nếu chưa có giá, báo ngừng tuyển sinh) (`2.2`) |
| `GET` | `/api/classes/paged` | Public | Lớp trực tiếp có phân trang |
| `GET` | `/api/classes/{id}` | Public | Chi tiết lớp trực tiếp |
| `GET` | `/api/schedules` | Public | Lịch tập / lịch khai giảng (`OPEN`/`FULL`/`EXPIRED`/`CANCELLED`) (`2.3`) |
| `GET` | `/api/promotions/active` | Public | Chương trình ưu đãi & mã giảm giá đang hiệu lực (`1.3.8`) |
| `GET` | `/api/promotions/preview` | Public | Kiểm tra áp mã giảm giá (`code`, `amount`, `courseId`) (`1.3.25`) |

### C. Tiếp nhận Lead, Khóa miễn phí 7 ngày & Liên hệ (`2.4`, `2.5`, `2.7`, `1.3.9`)
| Method | Endpoint | Auth | Mô tả SRS |
|---|---|---|---|
| `POST` | `/api/leads/consultation` | Public | Gửi đăng ký tư vấn khóa học (validate, chống spam `429`, báo Consultant) (`2.4`) |
| `POST` | `/api/free-courses/7-days/register` | Public | Đăng ký khóa miễn phí 7 ngày (chống trùng `409`, gửi email 7 video) (`2.5`) |
| `POST` | `/api/contacts` | Public | Gửi yêu cầu liên hệ (`2.7`) |
| `POST` | `/api/recruitment/apply` | Public | Gửi hồ sơ ứng tuyển tuyển dụng (`1.3.9`) |

### D. Tài khoản Học viên & Xác thực (`2.8`, `2.9`, `1.3.14`)
| Method | Endpoint | Auth | Mô tả SRS |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Đăng ký tài khoản `STUDENT` (BCrypt, chống trùng email `409`) (`2.8`) |
| `POST` | `/api/auth/login` | Public | Đăng nhập (lỗi chung `401`, khóa tạm `423` sau 5 lần sai) (`2.9`) |
| `POST` | `/api/auth/logout` | Bearer | Đăng xuất & hủy phiên JWT (`revoked_tokens`) (`2.9`) |
| `GET` / `PUT` | `/api/auth/me` | Bearer | Xem / cập nhật hồ sơ cá nhân |
| `POST` | `/api/auth/change-password` | Bearer | Đổi mật khẩu |
| `POST` | `/api/auth/forgot-password` | Public | Yêu cầu mã khôi phục mật khẩu (`1.3.14`) |
| `POST` | `/api/auth/reset-password` | Public | Đặt lại mật khẩu mới |

### E. Khóa học Online (LMS), Đặt mua, Thanh toán, Mã kích hoạt & Video (`2.10` – `2.16`)
| Method | Endpoint | Auth | Mô tả SRS |
|---|---|---|---|
| `GET` | `/api/courses` | Public | Danh mục khóa học Online (lọc `category`, `keyword`; ẩn `DRAFT`) (`2.10`) |
| `GET` | `/api/courses/{idOrSlug}` | Public | Chi tiết khóa Online & mục lục (không lộ URL video trả phí) (`2.10`) |
| `POST` | `/api/orders` | Bearer | Tạo đơn đặt mua khóa Online (snapshot giá, áp mã ưu đãi, check thay đổi giá `409`) (`2.11`) |
| `GET` | `/api/orders/my` | Bearer | Danh sách đơn hàng của tài khoản hiện tại |
| `GET` | `/api/orders/{orderCode}` | Bearer | Chi tiết đơn hàng của chính mình (chặn xem chéo `403`) |
| `PATCH` | `/api/orders/{orderCode}/cancel` | Bearer | Hủy đơn đang chờ thanh toán |
| `POST` | `/api/payments/orders/{orderCode}/pay` | Bearer | Chọn thanh toán `ONLINE_GATEWAY` / `BANK_TRANSFER` / `CASH` (`2.12`) |
| `POST` | `/api/payments/gateway/callback` | Public (HMAC) | Callback cổng thanh toán (kiểm tra chữ ký HMAC + chống cấp trùng) (`2.12`) |
| `GET` | `/api/payments/gateway/return` | Public (HMAC) | Return URL sau thanh toán cổng trực tuyến |
| `POST` | `/api/payments/{paymentId}/submit-proof` | Bearer | Nộp chứng từ chuyển khoản chờ Kế toán duyệt (không tự cấp quyền) (`2.12`) |
| `GET` | `/api/payments/my` | Bearer | Lịch sử giao dịch thanh toán của tài khoản hiện tại |
| `POST` | `/api/enrollments/activate-code` | Bearer | Kích hoạt khóa học bằng mã kích hoạt (`2.14`) |
| `GET` | `/api/enrollments/my` | Bearer | Danh sách khóa học Online đã đăng ký (`2.15`) |
| `GET` | `/api/courses/{courseId}/curriculum` | Bearer | Cấu trúc chương/bài học & tiến độ (bắt buộc có quyền học) (`2.16`) |
| `GET` | `/api/lessons/{lessonId}/play` | Bearer | Phát video bài học có bảo vệ (trả `signedVideoUrl` + `playbackToken` có thời hạn) (`2.16`) |
| `POST` | `/api/lessons/{lessonId}/progress` | Bearer | Cập nhật giây đã xem / hoàn thành bài học & % tiến độ khóa (`1.3.20`, `2.16`) |

### F. Quản trị Nội bộ, Tách quyền & Báo cáo (`2.13`, `2.17`, `2.18`)
| Nhóm | Endpoints | Vai trò được phép |
|---|---|---|
| **Xác nhận thanh toán thủ công (`2.13`)** | `GET /api/admin/payments/pending`, `GET /api/admin/payments`, `PATCH /api/admin/payments/{id}/approve`, `PATCH /api/admin/payments/{id}/reject` | `ACCOUNTANT`, `ADMIN` |
| **Đơn hàng & Hoàn tiền (`2.18`)** | `GET /api/admin/orders`, `PATCH /api/admin/orders/{id}/refund` | `ACCOUNTANT`, `ADMIN` |
| **CMS & Blog (`2.17`)** | `GET/POST/PUT/PATCH /api/admin/site-contents/**`, `GET/POST/PUT/PATCH/DELETE /api/admin/posts/**` | `CONTENT_EDITOR`, `ADMIN` |
| **Khóa học Online, Bài giảng, Lớp & Lịch (`2.17`)** | `GET/POST/PUT/PATCH /api/admin/courses/**`, `POST /api/admin/courses/{id}/modules`, `POST /api/admin/modules/{id}/lessons`, `PUT /api/admin/lessons/{id}`, `/api/admin/classes/**`, `/api/admin/schedules/**`, `/api/admin/promotions/**` | `COURSE_MANAGER`, `ADMIN` |
| **Mã kích hoạt & Quyền học (`2.14`)** | `GET/POST /api/admin/activation-codes`, `GET /api/admin/enrollments`, `PATCH /api/admin/enrollments/{id}/revoke` | `COURSE_MANAGER`, `ACCOUNTANT`, `ADMIN` |
| **Quản lý Lead (`2.18`)** | `GET /api/admin/leads`, `PATCH /api/admin/leads/{id}` | `CONSULTANT`, `ADMIN` |
| **Báo cáo tổng hợp (`1.3.26`, `2.18`)** | `GET /api/admin/reports/summary` (tách riêng doanh thu đã xác nhận vs đơn hủy/hoàn tiền) | `ADMIN`, `ACCOUNTANT`, `COURSE_MANAGER`, `CONSULTANT` |
| **Tài khoản, Phân quyền & Audit Log (`1.3.27`)** | `GET/POST/PATCH/DELETE /api/admin/users/**`, `GET /api/admin/users/roles`, `GET /api/admin/audit-logs`, `GET /api/notifications/emails` | `ADMIN` (riêng `/students` mở cho `CONSULTANT`/`COURSE_MANAGER`/`ACCOUNTANT`) |
