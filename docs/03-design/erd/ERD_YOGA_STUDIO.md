# ERD & Data Dictionary – ZenFlow Yoga Studio

CSDL PostgreSQL gồm 15 bảng chuẩn hóa theo WBS Nhóm 7:

```mermaid
erDiagram
    users ||--o{ member_subscriptions : "mua"
    membership_packages ||--o{ member_subscriptions : "thuộc"
    promotions ||--o{ member_subscriptions : "áp dụng"
    users ||--o{ instructors : "liên kết"
    instructors ||--o{ yoga_classes : "giảng dạy"
    yoga_classes ||--o{ class_schedules : "mở ca"
    class_schedules ||--o{ class_registrations : "có lượt đặt"
    users ||--o{ class_registrations : "đăng ký"
    member_subscriptions ||--o{ class_registrations : "trừ buổi"
    users ||--o{ payments : "thanh toán"
    users ||--o{ registration_cart_items : "chọn vào giỏ"
    users ||--o{ favorite_classes : "yêu thích"
    users ||--o{ notifications : "nhận"
    users ||--o{ chat_sessions : "trò chuyện"
    chat_sessions ||--o{ chat_messages : "chứa"
```

## Mô tả các bảng chính
1. `users`: Tài khoản 4 vai trò (`MEMBER`, `INSTRUCTOR`, `STAFF`, `ADMIN`), mật khẩu hash BCrypt, mã khôi phục mật khẩu.
2. `membership_packages`: Danh mục gói hội viên (số ngày, số buổi hoặc NULL = không giới hạn, cấp độ truy cập, giá).
3. `promotions`: Mã khuyến mãi (% hoặc tiền mặt, hạn dùng, giới hạn lượt).
4. `member_subscriptions`: Trạng thái gói đang dùng của từng hội viên (`ACTIVE`, `FROZEN`, `EXPIRED`, `CANCELLED`), `remaining_sessions`.
5. `instructors`: Hồ sơ huấn luyện viên Yoga.
6. `yoga_classes`: Danh mục lớp (`HATHA`, `VINYASA`, `YIN`, `ASHTANGA`, `MEDITATION`, `PILATES`), trình độ, giá vé lẻ.
7. `class_schedules`: Ca học cụ thể theo ngày/giờ, `booked_count` đồng bộ với `max_capacity`.
8. `registration_cart_items`: Giỏ đăng ký (gói tập + ca học) trước khi thanh toán một lần.
9. `favorite_classes`: Danh sách lớp yêu thích của hội viên.
10. `class_registrations`: Lượt đặt chỗ (`WEBSITE`, `STAFF`, `MESSENGER`, `ZALO_OA`), trạng thái `CONFIRMED`, `ATTENDED`, `CANCELLED`.
11. `payments`: Giao dịch VNPay/MoMo/Chuyển khoản/Tại quầy.
12. `notifications`: Thông báo xác nhận đặt lịch, hủy lịch, cảnh báo sắp hết hạn.
13. `chat_sessions`, `chat_messages`, `chat_response_cache`: Phiên chat đa kênh, hàng đợi chuyển nhân viên (`ESCALATED`) và cache câu trả lời AI.
