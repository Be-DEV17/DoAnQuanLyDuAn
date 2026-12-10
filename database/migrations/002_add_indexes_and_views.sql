-- =====================================================================
-- INDEXES & VIEWS (SRS v1.1)
-- =====================================================================

CREATE INDEX IF NOT EXISTS idx_users_role ON users(role_id);
CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON audit_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_site_contents_status ON site_contents(status, section_type);
CREATE INDEX IF NOT EXISTS idx_blog_posts_status_cat ON blog_posts(status, category);
CREATE INDEX IF NOT EXISTS idx_yoga_classes_status ON yoga_classes(publish_status, category);
CREATE INDEX IF NOT EXISTS idx_schedules_date_status ON class_schedules(schedule_date, status);
CREATE INDEX IF NOT EXISTS idx_online_courses_status_cat ON online_courses(status, category);
CREATE INDEX IF NOT EXISTS idx_lessons_course_order ON course_lessons(course_id, sort_order);
CREATE INDEX IF NOT EXISTS idx_leads_type_status ON leads(lead_type, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_leads_email_phone ON leads(email, phone);
CREATE INDEX IF NOT EXISTS idx_orders_user_status ON orders(user_id, status);
CREATE INDEX IF NOT EXISTS idx_payments_order_status ON payments(order_id, status);
CREATE INDEX IF NOT EXISTS idx_enrollments_user_status ON course_enrollments(user_id, status);
CREATE INDEX IF NOT EXISTS idx_lesson_progress_user ON lesson_progress(user_id, lesson_id);

CREATE OR REPLACE VIEW vw_confirmed_revenue_by_course AS
SELECT
    o.course_id,
    o.course_title_snapshot AS course_title,
    COUNT(CASE WHEN o.status IN ('PAID', 'COMPLETED') THEN 1 END) AS confirmed_orders,
    COALESCE(SUM(CASE WHEN o.status IN ('PAID', 'COMPLETED') THEN o.final_amount ELSE 0 END), 0) AS confirmed_revenue,
    COUNT(CASE WHEN o.status IN ('CANCELLED', 'REFUNDED') THEN 1 END) AS cancelled_or_refunded_orders,
    COALESCE(SUM(CASE WHEN o.status = 'REFUNDED' THEN o.final_amount ELSE 0 END), 0) AS refunded_amount
FROM orders o
GROUP BY o.course_id, o.course_title_snapshot;
