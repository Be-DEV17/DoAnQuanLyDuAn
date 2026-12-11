# Hướng dẫn Frontend Tích hợp API Backend (Chuẩn SRS v1.1)

- **Base URL:** `http://localhost:8085`
- **Swagger UI:** `http://localhost:8085/swagger-ui/index.html`
- **Định dạng phản hồi chuẩn:**
```json
{
  "success": true,
  "message": "...",
  "data": {},
  "timestamp": "2026-12-10T19:45:00"
}
```

## 1. Luồng Website Thương hiệu (Visitor / Prospect — Không cần đăng nhập)
1. **Trang chủ (`2.1`):** Gọi `GET /api/site/home` để render banner, giới thiệu, dịch vụ, lớp trực tiếp nổi bật, khóa học Online nổi bật, đội ngũ HLV và bài viết mới nhất.
2. **Trang Giới thiệu / Dịch vụ / Tuyển dụng / Liên hệ (`2.1`, `2.7`):** Gọi `GET /api/site/pages/{pageKey}`, `GET /api/site/services`, `GET /api/site/recruitment`, `GET /api/site/contact-info`.
3. **Lớp trực tiếp & Lịch tập (`2.2`, `2.3`):** Gọi `GET /api/classes` (hiển thị `priceDisplay` để tự động hiện `"Liên hệ"` khi chưa có giá, kiểm tra `acceptingEnrollment` cho lớp ngừng tuyển sinh) và `GET /api/schedules`.
4. **Blog & Video công khai (`2.6`):** Gọi `GET /api/posts?category=BLOG_YOGA|VIDEO_PUBLIC` và `GET /api/posts/{slug}`.
5. **Biểu mẫu chuyển đổi Lead (`2.4`, `2.5`, `2.7`):**
   - Tư vấn khóa học: `POST /api/leads/consultation`
   - Khóa học miễn phí 7 ngày: `POST /api/free-courses/7-days/register` (xử lý `409 Conflict` nếu email/SĐT đã đăng ký)
   - Liên hệ: `POST /api/contacts`

## 2. Luồng Học viên Yoga Online (Student — Cần JWT Bearer)
1. **Đăng ký / Đăng nhập (`2.8`, `2.9`):**
   - `POST /api/auth/register` hoặc `POST /api/auth/login` → lưu `data.accessToken` và gắn header `Authorization: Bearer <token>`.
   - Xử lý `423 Locked` (khóa tạm do sai mật khẩu 5 lần) và `401 Unauthorized` (phiên hết hạn/đăng xuất).
   - Đăng xuất: gọi `POST /api/auth/logout` rồi xóa token ở client.
2. **Xem khóa học & Đặt mua (`2.10`, `2.11`):**
   - `GET /api/courses` và `GET /api/courses/{id}` (kiểm tra `purchasable` trước khi bật nút Mua).
   - Kiểm tra mã giảm giá: `GET /api/promotions/preview?code=...&amount=...&courseId=...`.
   - Tạo đơn hàng: `POST /api/orders` với `{ courseId, promotionCode, expectedPrice }`.
3. **Thanh toán (`2.12`):**
   - Gọi `POST /api/payments/orders/{orderCode}/pay` với `{ method: "ONLINE_GATEWAY" | "BANK_TRANSFER" | "CASH" }`.
   - Nếu `ONLINE_GATEWAY`: redirect sang `data.gatewayUrl` (hoặc gọi callback HMAC trong môi trường kiểm thử).
   - Nếu `BANK_TRANSFER`: hiển thị `data.transferInstructions`, cho phép học viên gửi chứng từ qua `POST /api/payments/{paymentId}/submit-proof` và báo trạng thái *"Đang chờ Kế toán đối soát"*.
4. **Kích hoạt & Học bài Video (`2.14`, `2.15`, `2.16`):**
   - Nhập mã kích hoạt: `POST /api/enrollments/activate-code`.
   - Khóa học của tôi: `GET /api/enrollments/my`.
   - Mục lục & tiến độ khóa: `GET /api/courses/{courseId}/curriculum`.
   - Phát video bài học: `GET /api/lessons/{lessonId}/play` → dùng `data.signedVideoUrl` truyền vào video player (xử lý `403` chưa có quyền, `503` video bảo trì).
   - Lưu tiến độ: `POST /api/lessons/{lessonId}/progress` với `{ watchedSeconds, completed }`.

## 3. Luồng Quản trị Nội bộ theo Vai trò (`2.13`, `2.17`, `2.18`)
- **`CONTENT_EDITOR`:** Quản lý `/api/admin/site-contents/**` và `/api/admin/posts/**`. Luôn gửi kèm `version` hiện tại khi `PUT` để xử lý xung đột chỉnh sửa đồng thời (`409 Conflict`).
- **`COURSE_MANAGER`:** Quản lý `/api/admin/courses/**`, `/api/admin/classes/**`, `/api/admin/schedules/**`, `/api/admin/promotions/**`, `/api/admin/activation-codes`.
- **`CONSULTANT`:** Gọi `GET /api/admin/leads` và `PATCH /api/admin/leads/{id}` cập nhật trạng thái chăm sóc.
- **`ACCOUNTANT`:** Gọi `GET /api/admin/payments/pending`, `PATCH /api/admin/payments/{id}/approve` hoặc `/reject`, `GET /api/admin/orders`, `PATCH /api/admin/orders/{id}/refund`.
- **`ADMIN`:** Quản lý `/api/admin/users/**`, `GET /api/admin/reports/summary` (doanh thu đã xác nhận tách riêng đơn hủy/hoàn tiền), và `GET /api/admin/audit-logs`.
