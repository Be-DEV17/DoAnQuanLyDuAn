# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**, tổng cộng **69 API** và **23 bảng CSDL PostgreSQL** (toàn bộ API ngoài SRS đã được loại bỏ).

## 1. Công nghệ & Kiến trúc
- **Backend:** Java 17 · Spring Boot 3.3.5 · Spring Security (JWT + 7 vai trò RBAC) · Spring Data JPA · Maven (`backend/`)
- **Database:** PostgreSQL 16 (23 bảng + 15 index + view báo cáo doanh thu `vw_confirmed_revenue_by_course`) (`database/`)
- **Swagger UI:** `http://localhost:8085/swagger-ui/index.html`
- **Postman Collection:** `tests/postman/ZenFlow_Yoga_API.postman_collection.json` (61 requests, 120 assertions — Newman 100% PASS)
- **Tài liệu chi tiết:** `docs/03-design/api/API_DOCS.md`, `docs/03-design/api/FRONTEND_INTEGRATION_GUIDE.md`

## 2. 7 Vai trò chuẩn SRS (`1.2.2`, `1.4.1`) & Tài khoản Demo (Mật khẩu: `Yoga@123`)
| Vai trò | Email | Quyền chính |
|---|---|---|
| `STUDENT` | `student@yogadaily.vn`, `student2@yogadaily.vn` | Đăng ký/đăng nhập, mua khóa Online, thanh toán/nộp chứng từ, kích hoạt mã, học video & lưu tiến độ |
| `INSTRUCTOR` | `instructor@yogadaily.vn` | Giảng viên / Huấn luyện viên |
| `CONSULTANT` | `consultant@yogadaily.vn` | Tra cứu & cập nhật chăm sóc Lead, xem danh sách học viên & báo cáo |
| `CONTENT_EDITOR` | `editor@yogadaily.vn` | Quản lý nội dung website CMS, Blog & Video công khai (tách khỏi quyền thanh toán) |
| `COURSE_MANAGER` | `coursemanager@yogadaily.vn` | Quản lý lớp trực tiếp, lịch tập, khóa Online, chương/bài học, mã kích hoạt (tách khỏi quyền thanh toán) |
| `ACCOUNTANT` | `accountant@yogadaily.vn` | Xác nhận/từ chối thanh toán thủ công, đối soát đơn hàng, hoàn tiền (tách khỏi quyền nội dung/khóa học) |
| `ADMIN` | `admin@yogadaily.vn` | Quản trị tài khoản, phân quyền 7 vai trò, báo cáo tổng hợp & nhật ký thao tác `audit_logs` |

## 3. Lộ trình 7 cụm chức năng & Danh sách API đầy đủ (SRS `2.1` – `2.18`)
1. **Core Backend, PostgreSQL, Health & Audit Log (`feature/Kiet-tech-backend-core-setup`):** `GET /api/health`, `/swagger-ui.html`, `/v3/api-docs`, `GET /api/admin/audit-logs`.
2. **Auth & RBAC 7 vai trò (`feature/Kiet-tech-auth-rbac` — SRS `2.8`, `2.9`, `1.3.14`, `1.3.27`):** `POST /api/auth/register`, `/login` (khóa tạm `423` sau 5 lần sai), `/logout` (JWT blacklist), `GET/PUT /api/auth/me`, `/change-password`, `/forgot-password`, `/reset-password`, `/api/admin/users/**`, `/api/notifications/**`.
3. **Website CMS, Giới thiệu, Dịch vụ, Tuyển dụng & Blog/Video công khai (`feature/Kiet-tech-cms-blog` — SRS `2.1`, `2.6`, `2.7`, `2.17`):** `GET /api/site/home`, `/api/site/pages/**`, `/api/site/services`, `/api/site/recruitment`, `/api/site/contact-info`, `GET /api/posts/**` (ẩn `DRAFT`), `/api/admin/site-contents/**`, `/api/admin/posts/**` (kiểm soát xung đột `@Version`).
4. **Lớp trực tiếp, Lịch tập, HLV & Khuyến mãi (`feature/Kiet-tech-class-schedule` — SRS `2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`):** `GET /api/instructors`, `/api/classes/**`, `/api/schedules`, `/api/promotions/active`, `/api/promotions/preview`, `/api/admin/instructors/**`, `/api/admin/classes/**`, `/api/admin/schedules/**`, `/api/admin/promotions/**`.
5. **Tư vấn, Khóa miễn phí 7 ngày, Liên hệ & Quản lý Lead (`feature/Kiet-tech-lead-contact` — SRS `2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`):** `POST /api/leads/consultation`, `POST /api/free-courses/7-days/register`, `POST /api/contacts`, `POST /api/recruitment/apply`, `GET/PATCH /api/admin/leads/**`.
6. **Khóa học Online LMS, Mã kích hoạt, Phát Video bảo vệ & Tiến độ (`feature/Kiet-tech-course-management` — SRS `2.10`, `2.14`–`2.17`):** `GET /api/courses/**`, `POST /api/enrollments/activate-code`, `GET /api/enrollments/my`, `GET /api/courses/{id}/curriculum`, `GET /api/lessons/{id}/play` (signed URL + token có thời hạn), `POST /api/lessons/{id}/progress`, `/api/admin/courses/**`, `/api/admin/activation-codes`, `/api/admin/enrollments/**`.
7. **Đặt mua, Thanh toán Online & Thủ công, Hoàn tiền & Báo cáo (`feature/Kiet-tech-order-payment-report` — SRS `2.11`–`2.13`, `2.18`):** `POST/GET/PATCH /api/orders/**`, `POST /api/payments/orders/{code}/pay`, `/api/payments/gateway/callback`, `/api/payments/{id}/submit-proof`, `GET /api/admin/payments/pending`, `PATCH /api/admin/payments/{id}/approve`, `/reject`, `PATCH /api/admin/orders/{id}/refund`, `GET /api/admin/reports/summary`.

## 4. Chạy nhanh với Docker Compose
```powershell
docker compose up --build -d
```
- Backend API: `http://localhost:8085` | Swagger UI: `http://localhost:8085/swagger-ui/index.html`
- PostgreSQL 16: `localhost:5435` (`zenflow_yoga_v2` / `postgres` / `postgres`)
