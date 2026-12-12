# Backend – ZenFlow Yoga API v2 (Java 17 + Spring Boot 3.3)

Xây dựng hoàn chỉnh theo **Bảng WBS chi tiết (cấp 1 – 5)** của Nhóm 7:
- **Swagger UI (OpenAPI 3)**: `http://localhost:8080/swagger-ui.html`
- **Database mới**: `zenflow_yoga_v2` (PostgreSQL 14+ cho dev/prod; H2 PostgreSQL-mode cho profile `test` & `demo`)

## Các phân hệ chính (`com.yogastudio`)
- `common/` – `ApiResponse`, `PageResponse`, `GlobalExceptionHandler`, `RequestLoggingFilter`, `HealthController`
- `config/` – `AppProperties`, `CorsConfig`, `OpenApiConfig`, `DemoDataSeeder`
- `security/` – `JwtService`, `TokenBlacklistService` (Logout), `JwtAuthenticationFilter`, `SecurityConfig` (RBAC 4 vai trò + Permissions)
- `modules/auth/` – Đăng ký, đăng nhập JWT, đăng xuất, quên/đặt lại mật khẩu, đổi mật khẩu, hồ sơ cá nhân
- `modules/users/` – Quản lý tài khoản & phân quyền 4 vai trò (`ADMIN`, `STAFF`, `INSTRUCTOR`, `MEMBER`)
- `modules/catalog/` – CRUD Gói tập, Lớp học, Lịch học, HLV, Khuyến mãi; tìm kiếm/lọc đa tiêu chí, phân trang, lớp yêu thích
- `modules/memberships/` – Theo dõi gói, số buổi còn lại, bảo lưu/mở lại, cảnh báo gói sắp hết hạn
- `modules/cart/` – Giỏ đăng ký (gói tập & lớp học) + checkout áp mã khuyến mãi
- `modules/payments/` – Cổng thanh toán Sandbox (tạo phiên `PENDING` + callback HMAC + chống xử lý trùng idempotency)
- `modules/registrations/` – Đặt/Đổi/Hủy lớp có **Pessimistic Locking** chống overbooking đa kênh, điểm danh HLV, gửi email nhắc lịch `@Scheduled`
- `modules/notifications/` – Thông báo trong app + `EmailService` (SMTP & Outbox `email_logs`)
- `modules/ai_chat/` – Chatbot AI (Gemini + `YogaChatbotTools` + `PiiMasker` + `ChatResponseCache` TTL + `ESCALATED` Staff Handoff + Webhook Messenger & Zalo OA)
- `modules/reporting/` – Thống kê doanh thu, cảnh báo, Import/Export Excel (`.xlsx` Apache POI) & CSV

## Cách chạy nhanh
- **Chạy bộ test tự động 100% pass:** `cd backend && mvn clean test`
- **Chạy nhanh chế độ Demo (H2 tự nạp >= 50 bản ghi):** `.\scripts\run-backend.ps1 -Profile demo`
- **Khởi tạo DB PostgreSQL mới `zenflow_yoga_v2` & chạy thật:**
  1. `.\scripts\init-db.ps1`
  2. `.\scripts\run-backend.ps1`
- **Deploy bằng Docker:** `docker compose up --build -d`
