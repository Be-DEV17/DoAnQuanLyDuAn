# Báo cáo Kiểm thử Sống Toàn bộ REST API (Live Docker + PostgreSQL `zenflow_yoga_v2`)

* **Thời điểm chạy:** `2026-12-10 11:54:20 (+07:00)` (`runId=20261210115420`)
* **Môi trường:** Docker Compose (`zenflow-yoga-backend` tại `http://localhost:8085`, `zenflow-yoga-postgres` PostgreSQL 16 tại `localhost:5435`, database `zenflow_yoga_v2`)
* **Script kiểm thử:** [scripts/test-live-apis.ps1](file:///d:/DoAnQuanLyDuAn/scripts/test-live-apis.ps1)
* **Tổng kết:** **59 / 59 PASS (100%) — 0 FAIL**

---

## 1. Kết quả theo 15 nhóm API

| Nhóm API | Số test | Kết quả | Thời gian phản hồi tiêu biểu | Điểm xác minh chính |
|---|---|---|---|---|
| **00. Hệ thống & Swagger** | 3 | **3/3 PASS** | 27–55ms | `/api/health` (`database: UP`, `packagesCount: 5`), `/v3/api-docs`, `/swagger-ui/index.html` |
| **01. Xác thực & JWT** | 9 | **9/9 PASS** | 22–191ms | Đăng ký, Login 4 vai trò, `/me`, sửa hồ sơ, Logout thu hồi JWT (`401`), Quên & Đặt lại mật khẩu |
| **02. Phân quyền RBAC 4 vai trò** | 4 | **4/4 PASS** | 13–73ms | Member bị chặn `403`, Instructor xem lịch dạy `200`, Staff bị chặn đổi role `403`, Admin đủ 4 role + permissions |
| **03–04. Danh mục & Admin CRUD** | 8 | **8/8 PASS** | 20–87ms | Lọc `HATHA + BEGINNER`, phân trang `/classes/paged`, xem trước mã `ZENNEW10`, Yêu thích, Admin POST/DELETE gói |
| **05–07. Gói tập, Giỏ & Sandbox Payment** | 8 | **8/8 PASS** | 25–91ms | Thêm/xóa giỏ, tạo phiên `PENDING`, từ chối HMAC sai (`400`), callback hợp lệ (`SUCCESS`), idempotency, bảo lưu `FROZEN` & `ACTIVE` |
| **08–11. Đặt/Đổi/Hủy lớp, Email, Staff & HLV** | 6 | **6/6 PASS** | 28–104ms | Đặt lớp trừ buổi, đổi lịch (`reschedule`), hủy hoàn buổi (`8`), `email_logs >= 4`, Staff đặt hộ `ZALO_OA`, HLV điểm danh `ATTENDED` |
| **12. Chatbot AI (Trọng tâm)** | 13 | **13/13 PASS** | 15–87ms | Quick prompts, A–Z, đặt lịch, đau vai gáy, lịch trống, mã KM, gói cá nhân có JWT, PII Masking, Cache Hit, Escalation → Staff Reply → Resolve |
| **13. Webhook Messenger & Zalo OA** | 3 | **3/3 PASS** | 21–73ms | Verify challenge `LIVE_OK`, Meta `entry[].messaging[]` (`MESSENGER`), Zalo `user_send_text` (`ZALO_OA`) |
| **14–15. Thống kê, Excel & Import CSV** | 4 | **4/4 PASS** | 35–793ms | Dashboard Member/Admin, Export `.xlsx` (header `PK` hợp lệ), Import CSV tạo đồng thời user + gói |

---

## 2. Chi tiết kiểm chứng nhóm Chatbot AI (13/13 PASS)

| STT | Kịch bản kiểm thử trực tiếp trên Docker | HTTP | Thời gian | Xác nhận thực tế |
|---|---|---|---|---|
| 1 | `GET /api/ai-chat/quick-prompts` | 200 | 15ms | Trả về 8 câu hỏi gợi ý nhanh |
| 2 | Hỏi: *"Hướng dẫn sử dụng trang web từ A-Z"* | 200 | 65ms | Trả đủ 5 bước (Đăng ký → Gói hội viên → Đặt lịch → Cổng hội viên → Chatbot) |
| 3 | Hỏi: *"Cách đặt lịch lớp học như thế nào?"* | 200 | 63ms | Trả hướng dẫn đặt 1 chạm ở **Lịch lớp Yoga** & đặt qua **Giỏ đăng ký** |
| 4 | Hỏi: *"Tôi mới tập và hay đau vai gáy nên học lớp nào?"* | 200 | 74ms | Gợi ý lớp **Hatha** kèm ca trống thực tế từ PostgreSQL |
| 5 | Hỏi: *"Hôm nay có lịch lớp nào còn chỗ trống?"* | 200 | 87ms | Liệt kê ca `OPEN` kèm số chỗ trống thực tế |
| 6 | Hỏi: *"Hiện đang có mã khuyến mãi nào không?"* | 200 | 67ms | Trả đúng mã `ZENNEW10`, `YOGA100K`, `TET2027` từ DB |
| 7 | Hỏi (có JWT Linh): *"Kiểm tra gói hiện tại và số buổi còn lại của tôi"* | 200 | 67ms | Trả đúng **Gói Cơ Bản 8 Buổi** & số buổi còn lại của hội viên |
| 8 | **PII Masking:** gửi kèm SĐT `0912345678`, email `pii@gmail.com`, CCCD `079099001234` | 200 | 63ms | `maskedInput` thay toàn bộ thành `[SĐT_ẨN]`, `[EMAIL_ẨN]`, `[CCCD_ẨN]` |
| 9 | **Cache Hit:** lặp lại câu hỏi tổng quát lần 2 | 200 | 66ms | `reply.modelUsed == "cache-hit"` |
| 10 | **Escalation y tế:** *"Tôi bị thoát vị đĩa đệm L4-L5 có tập Ashtanga được không?"* | 200 | 69ms | `escalated == true`, `sessionStatus == "ESCALATED"` |
| 11 | Staff gọi `GET /api/ai-chat/escalated` | 200 | 35ms | Phiên chat xuất hiện ngay trong hàng đợi nhân viên |
| 12 | Staff gọi `POST /api/ai-chat/sessions/{id}/staff-reply` | 200 | 64ms | Lưu tin nhắn với `sender == "STAFF"` |
| 13 | Staff gọi `PATCH /api/ai-chat/sessions/{id}/resolve` | 200 | 25ms | Đóng phiên hỗ trợ chuyển sang `RESOLVED` |
