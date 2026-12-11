-- =====================================================================
-- SEED DATA (SRS v1.1)
-- Note: DemoDataSeeder.java populates full BCrypt users and complete
-- sample records automatically when the backend boots on an empty DB.
-- =====================================================================

INSERT INTO roles (code, name, description) VALUES
    ('STUDENT', 'Học viên', 'Tạo tài khoản, mua/kích hoạt khóa học Online, học bài và theo dõi tiến độ'),
    ('INSTRUCTOR', 'Huấn luyện viên / Giảng viên', 'Cung cấp nội dung chuyên môn và giảng dạy'),
    ('CONSULTANT', 'Nhân viên tư vấn', 'Tiếp nhận, chăm sóc Lead và cập nhật trạng thái tư vấn'),
    ('CONTENT_EDITOR', 'Nhân viên nội dung', 'Quản lý nội dung website, giới thiệu, dịch vụ, blog và video công khai'),
    ('COURSE_MANAGER', 'Quản lý đào tạo', 'Quản lý khóa học trực tiếp, lịch tập, khóa học Online, bài giảng và quyền học'),
    ('ACCOUNTANT', 'Nhân viên kế toán', 'Kiểm tra giao dịch, xác nhận thanh toán thủ công, đối soát và hoàn tiền'),
    ('ADMIN', 'Quản trị viên', 'Quản lý tài khoản nội bộ, phân quyền, báo cáo tổng hợp và nhật ký hệ thống')
ON CONFLICT (code) DO NOTHING;

INSERT INTO permissions (code, description) VALUES
    ('CONTENT_MANAGE', 'Quản lý trang giới thiệu, dịch vụ, blog, video công khai'),
    ('COURSE_MANAGE', 'Quản lý khóa học trực tiếp, lịch tập, khóa học Online, module, bài học'),
    ('LEAD_MANAGE', 'Xem và cập nhật trạng thái chăm sóc Lead/Tư vấn/Liên hệ'),
    ('PAYMENT_VERIFY', 'Xác nhận thanh toán thủ công, đối soát và hoàn tiền'),
    ('USER_MANAGE', 'Quản lý tài khoản và phân quyền'),
    ('REPORT_VIEW', 'Xem báo cáo thống kê theo phạm vi quyền'),
    ('AUDIT_VIEW', 'Xem nhật ký thao tác hệ thống')
ON CONFLICT (code) DO NOTHING;
