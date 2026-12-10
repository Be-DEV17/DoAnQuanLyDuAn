# DoAnQuanLyDuAn — Backend Hệ Thống Yoga Platform (Chuẩn SRS v1.1)

Hệ thống REST API Backend xây dựng bằng **Java 17 + Spring Boot 3.3.5 + PostgreSQL 16**, bám sát **100% đặc tả `SRS_v1.1` (Phần 1 & Phần 2: Mục `2.1` – `2.18`)**, phục vụ hai mảng nghiệp vụ liên kết:
1. **Website thương hiệu & Lớp trực tiếp:** Trang chủ, giới thiệu, dịch vụ, tuyển dụng, đội ngũ HLV, lớp học trực tiếp, lịch tập/lịch khai giảng, Blog/Video công khai, đăng ký tư vấn, khóa học miễn phí 7 ngày và liên hệ.
2. **Nền tảng học Yoga Online (LMS) & Quản trị vận hành:** Danh mục khóa học video, tài khoản học viên, đặt mua, thanh toán trực tuyến/chuyển khoản thủ công, mã kích hoạt, kiểm soát quyền phát video, theo dõi tiến độ học, báo cáo doanh thu tách riêng đơn hủy/hoàn tiền, phân quyền **7 vai trò tách biệt** và **nhật ký thao tác hệ thống (`audit_logs`)**.

---

## 1. Công nghệ & Kiến trúc

| Thành phần | Công nghệ / Phiên bản | Vị trí |
|---|---|---|
| **Backend** | Java 17 · Spring Boot 3.3.5 · Spring Web · Spring Security · Spring Data JPA · Maven | [`backend/`](backend/) |
| **Database** | PostgreSQL 16 (23 bảng chuẩn hóa SRS v1.1) + H2 PostgreSQL-mode (cho test/demo) | [`database/`](database/) |
| **Tài liệu API** | Springdoc OpenAPI 3 / Swagger UI (`/swagger-ui.html`, `/v3/api-docs`) | `OpenApiConfig.java` |
| **Triển khai** | Docker Multi-stage Build + Docker Compose (`postgres:16-alpine` + `temurin:17-jre-alpine`) | [`docker-compose.yml`](docker-compose.yml) |
| **Bảo mật & Logging** | BCrypt · Stateless Security · `@EnableMethodSecurity` · `RequestLoggingFilter` · `AuditLogService` | `security/`, `common/`, `modules/audit/` |

---

## 2. Đã thực hiện được gì ở Chức năng 1 (`feature/Kiet-tech-backend-core-setup`)

Nhánh hiện tại hoàn thiện toàn bộ **lớp nền tảng Core Backend + Schema CSDL PostgreSQL SRS v1.1 + Health Check + Audit Log**, đảm bảo biên dịch, chạy và test độc lập 100% làm gốc cho các nhánh chức năng tiếp theo:

### 2.1. Các hạng mục đã hoàn thành
- **Khung dự án Spring Boot 3 & Docker:**
  - `backend/pom.xml` (loại bỏ toàn bộ thư viện thừa ngoài SRS), `backend/Dockerfile`, `docker-compose.yml` (cổng PostgreSQL `5435`, Backend `8085`), `backend/.env.example`.
  - Cấu hình 3 môi trường: `application.properties` (PostgreSQL), `application-demo.properties` (H2), `application-test.properties` (JUnit).
  - `AppProperties`, `CorsConfig`, `OpenApiConfig` (tích hợp Bearer JWT scheme trên Swagger UI).
- **Chuẩn hóa phản hồi API, Xử lý lỗi toàn cục & Logging:**
  - `ApiResponse<T>` & `PageResponse<T>` thống nhất mọi response trả về dạng `{ success, message, data, timestamp }`.
  - `GlobalExceptionHandler` xử lý đầy đủ: `400 Bad Request` (validation), `401 Unauthorized`, `403 Forbidden`, `404 Not Found` (`ResourceNotFoundException` & `NoResourceFoundException`), `409 Conflict` (`ObjectOptimisticLockingFailureException` cho chống ghi đè đồng thời SRS `2.17`), `503 Service Unavailable` (lỗi kết nối DB), `500 Internal Server Error`.
  - `RequestLoggingFilter` ghi nhận phương thức, đường dẫn, người gọi, HTTP status và thời gian phản hồi (ms) cho mọi API.
- **Thiết kế CSDL PostgreSQL đầy đủ 23 bảng chuẩn SRS v1.1:**
  - [`database/schema/001_create_tables.sql`](database/schema/001_create_tables.sql):
    - *Xác thực & Quản trị (6 bảng):* `roles`, `permissions`, `role_permissions`, `users` (hỗ trợ khóa tạm sau nhiều lần sai mật khẩu), `revoked_tokens`, `audit_logs`.
    - *Website CMS & Blog (2 bảng):* `site_contents` (có `@Version`), `blog_posts` (có `@Version`).
    - *Lớp trực tiếp & Lịch tập (3 bảng):* `instructors`, `yoga_classes` (hỗ trợ `contact_for_price` & `CLOSED_ENROLLMENT`), `class_schedules`.
    - *Lead & Ưu đãi (2 bảng):* `leads` (`CONSULTATION` / `FREE_7_DAYS` / `CONTACT` / `RECRUITMENT`), `promotions`.
    - *Khóa học Online LMS, Đơn hàng, Thanh toán & Quyền học (8 bảng):* `online_courses`, `course_modules`, `course_lessons`, `orders`, `payments` (hỗ trợ đối soát chuyển khoản thủ công `verified_by`/`verified_at`), `activation_codes`, `course_enrollments`, `lesson_progress`.
    - *Thông báo & Email (2 bảng):* `notifications`, `email_logs`.
  - [`database/migrations/002_add_indexes_and_views.sql`](database/migrations/002_add_indexes_and_views.sql): 15 index tối ưu truy vấn + view `vw_confirmed_revenue_by_course` tách riêng doanh thu đã xác nhận với đơn hủy/hoàn tiền (SRS `2.18`).
  - [`database/seeds/001_seed_data.sql`](database/seeds/001_seed_data.sql): khởi tạo đủ **7 vai trò SRS** (`STUDENT`, `INSTRUCTOR`, `CONSULTANT`, `CONTENT_EDITOR`, `COURSE_MANAGER`, `ACCOUNTANT`, `ADMIN`) và **7 quyền gốc** (`CONTENT_MANAGE`, `COURSE_MANAGE`, `LEAD_MANAGE`, `PAYMENT_VERIFY`, `USER_MANAGE`, `REPORT_VIEW`, `AUDIT_VIEW`).
- **Module Nhật ký Hệ thống (`modules/audit/` — SRS `1.3.27`, `2.13`, `2.17`, `2.18`):**
  - `AuditLog`, `AuditLogRepository`, `AuditLogService` (chạy transaction độc lập `REQUIRES_NEW` để không làm mất log khi nghiệp vụ rollback), `AuditLogController`.
- **Chuẩn quy trình GitHub nhóm:** `.github/PULL_REQUEST_TEMPLATE.md` & `.gitignore` (chặn tuyệt đối `.env`, `target/`, `*.jar`).

### 2.2. Danh sách API đã hoạt động trên nhánh Chức năng 1

| Method | Endpoint | Quyền truy cập | Query Params | Mô tả & Mã phản hồi |
|---|---|---|---|---|
| `GET` | `/api/health` | Public | — | Kiểm tra trạng thái Backend (`UP`), kết nối CSDL (`database: UP/DOWN`) và tổng số bản ghi `audit_logs`. Trả `200 OK`. |
| `GET` | `/swagger-ui.html` | Public | — | Giao diện tài liệu API tương tác Swagger UI. |
| `GET` | `/v3/api-docs` | Public | — | Đặc tả OpenAPI 3 JSON. Trả `200 OK`. |
| `GET` | `/actuator/health` | Public | — | Spring Boot Actuator health check cho Docker/DevOps. |
| `GET` | `/api/admin/audit-logs` | `ROLE_ADMIN` | `entityType` (tuỳ chọn), `actorId` (tuỳ chọn) | Tra cứu tối đa 100 nhật ký thao tác gần nhất theo loại đối tượng hoặc người thực hiện (SRS `1.3.27`). Chưa đăng nhập trả `401`, không phải `ADMIN` trả `403`, hợp lệ trả `200 OK`. |

**Ví dụ phản hồi `GET /api/health`:**
```json
{
  "success": true,
  "message": "Hệ thống hoạt động bình thường",
  "data": {
    "status": "UP",
    "service": "Yoga Platform Backend API (SRS v1.1)",
    "time": "2026-12-10T21:18:18",
    "database": "UP",
    "auditLogsCount": 0
  },
  "timestamp": "2026-12-10T21:18:18"
}
```

**Ví dụ phản hồi `GET /api/admin/audit-logs?entityType=SYSTEM` (`ROLE_ADMIN`):**
```json
{
  "success": true,
  "message": "OK",
  "data": [
    {
      "id": 1,
      "actorId": 1,
      "actorEmail": "admin@yogadaily.vn",
      "actorRole": "ADMIN",
      "action": "CORE_INIT_TEST",
      "entityType": "SYSTEM",
      "entityId": "1",
      "summary": "Kiểm thử ghi nhật ký hệ thống",
      "createdAt": "2026-12-10T21:18:18"
    }
  ],
  "timestamp": "2026-12-10T21:18:18"
}
```

### 2.3. Kết quả kiểm thử tự động trên nhánh Chức năng 1
Chạy `mvn clean package` với `CoreHealthAndAuditIntegrationTest`:
- `healthAndOpenApiDocsArePubliclyAccessible` — **PASS** (`/api/health` -> `200`, `database=UP`; `/v3/api-docs` -> `200`)
- `auditLogsRequireAdminRole` — **PASS** (chưa đăng nhập -> `401 Unauthorized`)
- `studentCannotViewAuditLogs` — **PASS** (vai trò `STUDENT` -> `403 Forbidden`)
- `adminCanViewRecordedAuditLogs` — **PASS** (vai trò `ADMIN` -> `200 OK`, ghi & đọc đúng bản ghi `AuditLog`)
- **Tổng kết:** **4/4 tests PASS, 0 failures, 0 errors — `BUILD SUCCESS`**.

---

## 3. Lộ trình tổng thể 7 cụm Chức năng Backend SRS v1.1 (`2.1` – `2.18`)

Các chức năng được tách nhánh và push tuần tự theo quy trình GitHub nhóm:

| STT | Cụm chức năng (Mục SRS) | Tên nhánh (`feature/Kiet-tech-...`) | Các nhóm API chính | Trạng thái |
|---|---|---|---|---|
| **1** | Khung Backend, CSDL PostgreSQL 23 bảng, Health & Audit Log (`1.3.27`) | `feature/Kiet-tech-backend-core-setup` | `GET /api/health`, `/swagger-ui.html`, `/v3/api-docs`, `GET /api/admin/audit-logs` | **Hoàn thành (Nhánh hiện tại)** |
| **2** | Tài khoản Học viên, Đăng nhập/Đăng xuất, Khóa tạm thử sai & Phân quyền 7 vai trò (`2.8`, `2.9`, `1.3.14`, `1.3.27`) | `feature/Kiet-tech-auth-rbac` | `/api/auth/register`, `/login`, `/logout`, `/me`, `/change-password`, `/forgot-password`, `/reset-password`, `/api/admin/users/**`, `/api/notifications/**` | Chờ push sau PR #1 |
| **3** | Trang chủ, Giới thiệu, Dịch vụ, Tuyển dụng, Thông tin liên hệ & Blog/Video công khai (`2.1`, `2.6`, `2.7`, `2.17`) | `feature/Kiet-tech-cms-blog` | `/api/site/home`, `/api/site/pages/**`, `/api/site/services`, `/api/site/recruitment`, `/api/site/contact-info`, `/api/posts/**`, `/api/admin/site-contents/**`, `/api/admin/posts/**` | Chờ push |
| **4** | Lớp trực tiếp, Lịch tập / Lịch khai giảng, Đội ngũ HLV & Ưu đãi/Voucher (`2.2`, `2.3`, `1.3.2`, `1.3.8`, `1.3.25`) | `feature/Kiet-tech-class-schedule` | `/api/instructors`, `/api/classes/**`, `/api/schedules`, `/api/promotions/active`, `/api/promotions/preview`, `/api/admin/classes/**`, `/api/admin/schedules/**`, `/api/admin/promotions/**` | Chờ push |
| **5** | Đăng ký tư vấn, Khóa miễn phí 7 ngày, Liên hệ, Ứng tuyển & Quản lý Lead (`2.4`, `2.5`, `2.7`, `1.3.9`, `2.18`) | `feature/Kiet-tech-lead-contact` | `POST /api/leads/consultation`, `POST /api/free-courses/7-days/register`, `POST /api/contacts`, `POST /api/recruitment/apply`, `/api/admin/leads/**` | Chờ push |
| **6** | Khóa học Online (LMS), Chương/Bài học, Mã kích hoạt, Phát Video có bảo vệ & Tiến độ (`2.10`, `2.14`–`2.17`) | `feature/Kiet-tech-course-management` | `GET /api/courses/**`, `POST /api/enrollments/activate-code`, `GET /api/enrollments/my`, `GET /api/courses/{id}/curriculum`, `GET /api/lessons/{id}/play`, `POST /api/lessons/{id}/progress`, `/api/admin/courses/**`, `/api/admin/activation-codes` | Chờ push |
| **7** | Đặt mua khóa học, Thanh toán Online HMAC, Xác nhận Thanh toán Thủ công, Hoàn tiền & Báo cáo (`2.11`–`2.13`, `2.18`) | `feature/Kiet-tech-order-payment-report` | `/api/orders/**`, `/api/payments/orders/{code}/pay`, `/api/payments/gateway/callback`, `/api/payments/{id}/submit-proof`, `/api/admin/payments/pending`, `/approve`, `/reject`, `/api/admin/orders/{id}/refund`, `GET /api/admin/reports/summary` | Chờ push |

---

## 4. Cấu trúc thư mục hiện tại (Chức năng 1)

```text
DoAnQuanLyDuAn/
├── .github/
│   └── PULL_REQUEST_TEMPLATE.md       # Mẫu Pull Request chuẩn nhóm
├── backend/
│   ├── Dockerfile                     # Multi-stage Maven + Temurin JRE 17
│   ├── pom.xml                        # Spring Boot 3.3.5 + PostgreSQL + OpenAPI 3
│   ├── .env.example                   # Biến môi trường mẫu (KHÔNG commit .env)
│   └── src/
│       ├── main/java/com/yogastudio/
│       │   ├── YogaStudioApplication.java
│       │   ├── common/                # ApiResponse, PageResponse, GlobalExceptionHandler, HealthController, RequestLoggingFilter
│       │   ├── config/                # AppProperties, CorsConfig, OpenApiConfig
│       │   ├── security/              # AuthPrincipal, SecurityConfig
│       │   └── modules/audit/         # AuditLog, AuditLogRepository, AuditLogService, AuditLogController
│       └── test/java/com/yogastudio/
│           └── CoreHealthAndAuditIntegrationTest.java
├── database/
│   ├── schema/001_create_tables.sql   # 23 bảng chuẩn SRS v1.1
│   ├── migrations/002_add_indexes_and_views.sql
│   └── seeds/001_seed_data.sql        # 7 vai trò SRS & quyền gốc
└── docker-compose.yml                 # PostgreSQL 16 (5435) + Backend (8085)
```

---

## 5. Hướng dẫn cài đặt, chạy và kiểm thử

### Cách 1: Chạy bằng Docker Compose (Khuyến nghị)
```powershell
docker compose up --build -d
```
- Backend API: `http://localhost:8085`
- Health Check: `http://localhost:8085/api/health`
- Swagger UI: `http://localhost:8085/swagger-ui/index.html`
- PostgreSQL 16: `localhost:5435` (DB: `zenflow_yoga_v2`, user: `postgres`, pass: `postgres`)

### Cách 2: Chạy trực tiếp bằng Maven (Java 17+)
1. Tạo file môi trường:
   ```powershell
   Copy-Item backend\.env.example backend\.env
   ```
2. Chạy kiểm thử tự động & đóng gói:
   ```powershell
   cd backend
   mvn clean package
   ```
3. Chạy ứng dụng (profile `demo` dùng H2 trong RAM không cần cài PostgreSQL):
   ```powershell
   mvn spring-boot:run -Dspring-boot.run.profiles=demo
   ```

---

## 6. Quy trình làm việc trên GitHub của nhóm
- **Nhánh gốc bảo vệ:** `main`, `Develop` — **không chỉnh sửa và không push trực tiếp**.
- **Quy ước đặt tên nhánh:** `feature/<ten>-tech-<chuc-nang>` (tạo mới từ `Develop`).
- **Pull Request:** luôn chọn `base: Develop ← compare: feature/<ten>-tech-<chuc-nang>`, tiêu đề `[TECH] <Tên> - <Chức năng>`, kiểm tra Build/Test/Conflict trước khi gửi link PR vào nhóm.
- **Không tự merge:** sau khi tạo PR, gửi link vào nhóm để `@Kiet` kiểm tra trước và `@Thang` thực hiện merge vào `Develop`.
