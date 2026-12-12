# Database – PostgreSQL (11 bảng chuẩn hóa)

```text
database/
├── schema/       # 001_create_tables.sql (DDL PostgreSQL đầy đủ 11 bảng + constraints)
├── migrations/   # 002_add_indexes_and_views.sql (indexes hiệu năng + views thống kê)
└── seeds/        # 001_seed_data.sql (tài khoản demo, 5 gói hội viên, 5 HLV, 8 lớp, lịch 7 ngày)
```

## Quy tắc
1. ERD & Data Dictionary lưu tại `docs/03-design/erd/ERD_YOGA_STUDIO.md`.
2. Mọi thay đổi schema sau khi khởi tạo phải tạo file migration mới (`003_...sql`).
3. Mật khẩu tài khoản demo được hash chuẩn BCrypt (`$2a$10$...`).
4. Chatbot AI chỉ được phép gợi ý lớp học, lịch tập và gói hội viên có trong CSDL.
