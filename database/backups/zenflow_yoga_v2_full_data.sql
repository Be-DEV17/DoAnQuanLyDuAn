--
-- PostgreSQL database dump
--

\restrict vA9Z4kZKzw3pk2KTCDd8wFex01OF9vBtDXGyowBMqRRcQQPXH6ldbkdilKuc9KL

-- Dumped from database version 19.0
-- Dumped by pg_dump version 19.0

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.yoga_classes DROP CONSTRAINT IF EXISTS yoga_classes_instructor_id_fkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_role_id_fkey;
ALTER TABLE IF EXISTS ONLY public.site_contents DROP CONSTRAINT IF EXISTS site_contents_updated_by_fkey;
ALTER TABLE IF EXISTS ONLY public.role_permissions DROP CONSTRAINT IF EXISTS role_permissions_role_id_fkey;
ALTER TABLE IF EXISTS ONLY public.role_permissions DROP CONSTRAINT IF EXISTS role_permissions_permission_id_fkey;
ALTER TABLE IF EXISTS ONLY public.promotions DROP CONSTRAINT IF EXISTS promotions_applicable_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_verified_by_fkey;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_order_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.online_courses DROP CONSTRAINT IF EXISTS online_courses_instructor_id_fkey;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.lesson_progress DROP CONSTRAINT IF EXISTS lesson_progress_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.lesson_progress DROP CONSTRAINT IF EXISTS lesson_progress_lesson_id_fkey;
ALTER TABLE IF EXISTS ONLY public.lesson_progress DROP CONSTRAINT IF EXISTS lesson_progress_enrollment_id_fkey;
ALTER TABLE IF EXISTS ONLY public.leads DROP CONSTRAINT IF EXISTS leads_assigned_to_fkey;
ALTER TABLE IF EXISTS ONLY public.instructors DROP CONSTRAINT IF EXISTS instructors_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_reviews DROP CONSTRAINT IF EXISTS course_reviews_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_reviews DROP CONSTRAINT IF EXISTS course_reviews_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_modules DROP CONSTRAINT IF EXISTS course_modules_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_lessons DROP CONSTRAINT IF EXISTS course_lessons_module_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_lessons DROP CONSTRAINT IF EXISTS course_lessons_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS course_enrollments_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS course_enrollments_order_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS course_enrollments_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS course_enrollments_activation_code_id_fkey;
ALTER TABLE IF EXISTS ONLY public.class_schedules DROP CONSTRAINT IF EXISTS class_schedules_instructor_id_fkey;
ALTER TABLE IF EXISTS ONLY public.class_schedules DROP CONSTRAINT IF EXISTS class_schedules_class_id_fkey;
ALTER TABLE IF EXISTS ONLY public.class_registrations DROP CONSTRAINT IF EXISTS class_registrations_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.class_registrations DROP CONSTRAINT IF EXISTS class_registrations_schedule_id_fkey;
ALTER TABLE IF EXISTS ONLY public.class_registrations DROP CONSTRAINT IF EXISTS class_registrations_class_id_fkey;
ALTER TABLE IF EXISTS ONLY public.cancellation_requests DROP CONSTRAINT IF EXISTS cancellation_requests_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.cancellation_requests DROP CONSTRAINT IF EXISTS cancellation_requests_reviewed_by_fkey;
ALTER TABLE IF EXISTS ONLY public.cancellation_requests DROP CONSTRAINT IF EXISTS cancellation_requests_order_id_fkey;
ALTER TABLE IF EXISTS ONLY public.cancellation_requests DROP CONSTRAINT IF EXISTS cancellation_requests_enrollment_id_fkey;
ALTER TABLE IF EXISTS ONLY public.cancellation_requests DROP CONSTRAINT IF EXISTS cancellation_requests_course_id_fkey;
ALTER TABLE IF EXISTS ONLY public.blog_posts DROP CONSTRAINT IF EXISTS blog_posts_updated_by_fkey;
ALTER TABLE IF EXISTS ONLY public.audit_logs DROP CONSTRAINT IF EXISTS audit_logs_actor_id_fkey;
ALTER TABLE IF EXISTS ONLY public.activation_codes DROP CONSTRAINT IF EXISTS activation_codes_created_by_fkey;
ALTER TABLE IF EXISTS ONLY public.activation_codes DROP CONSTRAINT IF EXISTS activation_codes_course_id_fkey;
DROP INDEX IF EXISTS public.idx_yoga_classes_status;
DROP INDEX IF EXISTS public.idx_users_role;
DROP INDEX IF EXISTS public.idx_site_contents_status;
DROP INDEX IF EXISTS public.idx_schedules_date_status;
DROP INDEX IF EXISTS public.idx_payments_order_status;
DROP INDEX IF EXISTS public.idx_orders_user_status;
DROP INDEX IF EXISTS public.idx_online_courses_status_cat;
DROP INDEX IF EXISTS public.idx_lessons_course_order;
DROP INDEX IF EXISTS public.idx_lesson_progress_user;
DROP INDEX IF EXISTS public.idx_leads_type_status;
DROP INDEX IF EXISTS public.idx_leads_email_phone;
DROP INDEX IF EXISTS public.idx_enrollments_user_status;
DROP INDEX IF EXISTS public.idx_class_registrations_channel_status;
DROP INDEX IF EXISTS public.idx_chat_sessions_channel_ext;
DROP INDEX IF EXISTS public.idx_blog_posts_status_cat;
DROP INDEX IF EXISTS public.idx_audit_logs_entity;
DROP INDEX IF EXISTS public.idx_audit_logs_created;
ALTER TABLE IF EXISTS ONLY public.yoga_classes DROP CONSTRAINT IF EXISTS yoga_classes_pkey;
ALTER TABLE IF EXISTS ONLY public.yoga_classes DROP CONSTRAINT IF EXISTS yoga_classes_code_key;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_pkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_email_key;
ALTER TABLE IF EXISTS ONLY public.chat_sessions DROP CONSTRAINT IF EXISTS ukt703kyd2aii73xrxjn5ex6dcv;
ALTER TABLE IF EXISTS ONLY public.class_registrations DROP CONSTRAINT IF EXISTS ukk7n3u5whbyukk7v8cqt7twhdg;
ALTER TABLE IF EXISTS ONLY public.course_reviews DROP CONSTRAINT IF EXISTS ukclkpkumtu8netk6ldp6od66ws;
ALTER TABLE IF EXISTS ONLY public.lesson_progress DROP CONSTRAINT IF EXISTS uk7lok1iwll7jsobapv1rmr563;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS uk2ikyy9u68ld3vnvq089m4j1xg;
ALTER TABLE IF EXISTS ONLY public.social_channel_links DROP CONSTRAINT IF EXISTS social_channel_links_pkey;
ALTER TABLE IF EXISTS ONLY public.social_channel_links DROP CONSTRAINT IF EXISTS social_channel_links_config_key_key;
ALTER TABLE IF EXISTS ONLY public.site_contents DROP CONSTRAINT IF EXISTS site_contents_pkey;
ALTER TABLE IF EXISTS ONLY public.site_contents DROP CONSTRAINT IF EXISTS site_contents_page_key_key;
ALTER TABLE IF EXISTS ONLY public.roles DROP CONSTRAINT IF EXISTS roles_pkey;
ALTER TABLE IF EXISTS ONLY public.roles DROP CONSTRAINT IF EXISTS roles_code_key;
ALTER TABLE IF EXISTS ONLY public.role_permissions DROP CONSTRAINT IF EXISTS role_permissions_pkey;
ALTER TABLE IF EXISTS ONLY public.revoked_tokens DROP CONSTRAINT IF EXISTS revoked_tokens_token_hash_key;
ALTER TABLE IF EXISTS ONLY public.revoked_tokens DROP CONSTRAINT IF EXISTS revoked_tokens_pkey;
ALTER TABLE IF EXISTS ONLY public.promotions DROP CONSTRAINT IF EXISTS promotions_pkey;
ALTER TABLE IF EXISTS ONLY public.promotions DROP CONSTRAINT IF EXISTS promotions_code_key;
ALTER TABLE IF EXISTS ONLY public.permissions DROP CONSTRAINT IF EXISTS permissions_pkey;
ALTER TABLE IF EXISTS ONLY public.permissions DROP CONSTRAINT IF EXISTS permissions_code_key;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_transaction_ref_key;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_pkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_pkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_order_code_key;
ALTER TABLE IF EXISTS ONLY public.online_courses DROP CONSTRAINT IF EXISTS online_courses_slug_key;
ALTER TABLE IF EXISTS ONLY public.online_courses DROP CONSTRAINT IF EXISTS online_courses_pkey;
ALTER TABLE IF EXISTS ONLY public.online_courses DROP CONSTRAINT IF EXISTS online_courses_code_key;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_pkey;
ALTER TABLE IF EXISTS ONLY public.lesson_progress DROP CONSTRAINT IF EXISTS lesson_progress_user_id_lesson_id_key;
ALTER TABLE IF EXISTS ONLY public.lesson_progress DROP CONSTRAINT IF EXISTS lesson_progress_pkey;
ALTER TABLE IF EXISTS ONLY public.leads DROP CONSTRAINT IF EXISTS leads_pkey;
ALTER TABLE IF EXISTS ONLY public.instructors DROP CONSTRAINT IF EXISTS instructors_pkey;
ALTER TABLE IF EXISTS ONLY public.email_logs DROP CONSTRAINT IF EXISTS email_logs_pkey;
ALTER TABLE IF EXISTS ONLY public.course_reviews DROP CONSTRAINT IF EXISTS course_reviews_pkey;
ALTER TABLE IF EXISTS ONLY public.course_reviews DROP CONSTRAINT IF EXISTS course_reviews_course_id_user_id_key;
ALTER TABLE IF EXISTS ONLY public.course_modules DROP CONSTRAINT IF EXISTS course_modules_pkey;
ALTER TABLE IF EXISTS ONLY public.course_lessons DROP CONSTRAINT IF EXISTS course_lessons_pkey;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS course_enrollments_user_id_course_id_key;
ALTER TABLE IF EXISTS ONLY public.course_enrollments DROP CONSTRAINT IF EXISTS course_enrollments_pkey;
ALTER TABLE IF EXISTS ONLY public.class_schedules DROP CONSTRAINT IF EXISTS class_schedules_pkey;
ALTER TABLE IF EXISTS ONLY public.class_registrations DROP CONSTRAINT IF EXISTS class_registrations_schedule_id_user_id_key;
ALTER TABLE IF EXISTS ONLY public.class_registrations DROP CONSTRAINT IF EXISTS class_registrations_pkey;
ALTER TABLE IF EXISTS ONLY public.chatbot_faqs DROP CONSTRAINT IF EXISTS chatbot_faqs_pkey;
ALTER TABLE IF EXISTS ONLY public.chat_sessions DROP CONSTRAINT IF EXISTS chat_sessions_pkey;
ALTER TABLE IF EXISTS ONLY public.chat_messages DROP CONSTRAINT IF EXISTS chat_messages_pkey;
ALTER TABLE IF EXISTS ONLY public.channel_tokens DROP CONSTRAINT IF EXISTS channel_tokens_pkey;
ALTER TABLE IF EXISTS ONLY public.channel_tokens DROP CONSTRAINT IF EXISTS channel_tokens_channel_key;
ALTER TABLE IF EXISTS ONLY public.cancellation_requests DROP CONSTRAINT IF EXISTS cancellation_requests_pkey;
ALTER TABLE IF EXISTS ONLY public.blog_posts DROP CONSTRAINT IF EXISTS blog_posts_slug_key;
ALTER TABLE IF EXISTS ONLY public.blog_posts DROP CONSTRAINT IF EXISTS blog_posts_pkey;
ALTER TABLE IF EXISTS ONLY public.audit_logs DROP CONSTRAINT IF EXISTS audit_logs_pkey;
ALTER TABLE IF EXISTS ONLY public.activation_codes DROP CONSTRAINT IF EXISTS activation_codes_pkey;
ALTER TABLE IF EXISTS ONLY public.activation_codes DROP CONSTRAINT IF EXISTS activation_codes_code_key;
ALTER TABLE IF EXISTS public.yoga_classes ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.users ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.social_channel_links ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.site_contents ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.roles ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.revoked_tokens ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.promotions ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.permissions ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.payments ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.orders ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.online_courses ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.notifications ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.lesson_progress ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.leads ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.instructors ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.email_logs ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.course_reviews ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.course_modules ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.course_lessons ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.course_enrollments ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.class_schedules ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.class_registrations ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.channel_tokens ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.cancellation_requests ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.blog_posts ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.audit_logs ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.activation_codes ALTER COLUMN id DROP DEFAULT;
DROP SEQUENCE IF EXISTS public.yoga_classes_id_seq;
DROP TABLE IF EXISTS public.yoga_classes;
DROP VIEW IF EXISTS public.vw_confirmed_revenue_by_course;
DROP SEQUENCE IF EXISTS public.users_id_seq;
DROP TABLE IF EXISTS public.users;
DROP SEQUENCE IF EXISTS public.social_channel_links_id_seq;
DROP TABLE IF EXISTS public.social_channel_links;
DROP SEQUENCE IF EXISTS public.site_contents_id_seq;
DROP TABLE IF EXISTS public.site_contents;
DROP SEQUENCE IF EXISTS public.roles_id_seq;
DROP TABLE IF EXISTS public.roles;
DROP TABLE IF EXISTS public.role_permissions;
DROP SEQUENCE IF EXISTS public.revoked_tokens_id_seq;
DROP TABLE IF EXISTS public.revoked_tokens;
DROP SEQUENCE IF EXISTS public.promotions_id_seq;
DROP TABLE IF EXISTS public.promotions;
DROP SEQUENCE IF EXISTS public.permissions_id_seq;
DROP TABLE IF EXISTS public.permissions;
DROP SEQUENCE IF EXISTS public.payments_id_seq;
DROP TABLE IF EXISTS public.payments;
DROP SEQUENCE IF EXISTS public.orders_id_seq;
DROP TABLE IF EXISTS public.orders;
DROP SEQUENCE IF EXISTS public.online_courses_id_seq;
DROP TABLE IF EXISTS public.online_courses;
DROP SEQUENCE IF EXISTS public.notifications_id_seq;
DROP TABLE IF EXISTS public.notifications;
DROP SEQUENCE IF EXISTS public.lesson_progress_id_seq;
DROP TABLE IF EXISTS public.lesson_progress;
DROP SEQUENCE IF EXISTS public.leads_id_seq;
DROP TABLE IF EXISTS public.leads;
DROP SEQUENCE IF EXISTS public.instructors_id_seq;
DROP TABLE IF EXISTS public.instructors;
DROP SEQUENCE IF EXISTS public.email_logs_id_seq;
DROP TABLE IF EXISTS public.email_logs;
DROP SEQUENCE IF EXISTS public.course_reviews_id_seq;
DROP TABLE IF EXISTS public.course_reviews;
DROP SEQUENCE IF EXISTS public.course_modules_id_seq;
DROP TABLE IF EXISTS public.course_modules;
DROP SEQUENCE IF EXISTS public.course_lessons_id_seq;
DROP TABLE IF EXISTS public.course_lessons;
DROP SEQUENCE IF EXISTS public.course_enrollments_id_seq;
DROP TABLE IF EXISTS public.course_enrollments;
DROP SEQUENCE IF EXISTS public.class_schedules_id_seq;
DROP TABLE IF EXISTS public.class_schedules;
DROP SEQUENCE IF EXISTS public.class_registrations_id_seq;
DROP TABLE IF EXISTS public.class_registrations;
DROP TABLE IF EXISTS public.chatbot_faqs;
DROP TABLE IF EXISTS public.chat_sessions;
DROP TABLE IF EXISTS public.chat_messages;
DROP SEQUENCE IF EXISTS public.channel_tokens_id_seq;
DROP TABLE IF EXISTS public.channel_tokens;
DROP SEQUENCE IF EXISTS public.cancellation_requests_id_seq;
DROP TABLE IF EXISTS public.cancellation_requests;
DROP SEQUENCE IF EXISTS public.blog_posts_id_seq;
DROP TABLE IF EXISTS public.blog_posts;
DROP SEQUENCE IF EXISTS public.audit_logs_id_seq;
DROP TABLE IF EXISTS public.audit_logs;
DROP SEQUENCE IF EXISTS public.activation_codes_id_seq;
DROP TABLE IF EXISTS public.activation_codes;
SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: activation_codes; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.activation_codes (
    id bigint NOT NULL,
    code character varying(60) NOT NULL,
    course_id bigint NOT NULL,
    max_uses integer DEFAULT 1 NOT NULL,
    used_count integer DEFAULT 0 NOT NULL,
    expires_at timestamp without time zone,
    active boolean DEFAULT true NOT NULL,
    created_by bigint,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.activation_codes OWNER TO postgres;

--
-- Name: activation_codes_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.activation_codes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.activation_codes_id_seq OWNER TO postgres;

--
-- Name: activation_codes_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.activation_codes_id_seq OWNED BY public.activation_codes.id;


--
-- Name: audit_logs; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.audit_logs (
    id bigint NOT NULL,
    actor_id bigint,
    actor_email character varying(150),
    actor_role character varying(30),
    action character varying(80) NOT NULL,
    entity_type character varying(60) NOT NULL,
    entity_id character varying(60),
    summary character varying(500),
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.audit_logs OWNER TO postgres;

--
-- Name: audit_logs_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.audit_logs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.audit_logs_id_seq OWNER TO postgres;

--
-- Name: audit_logs_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.audit_logs_id_seq OWNED BY public.audit_logs.id;


--
-- Name: blog_posts; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.blog_posts (
    id bigint NOT NULL,
    slug character varying(160) NOT NULL,
    title character varying(220) NOT NULL,
    category character varying(40) NOT NULL,
    summary text,
    content text NOT NULL,
    thumbnail_url character varying(500),
    video_url character varying(500),
    fallback_video_url character varying(500),
    author_name character varying(120) NOT NULL,
    status character varying(20) DEFAULT 'DRAFT'::character varying NOT NULL,
    published_at timestamp without time zone,
    version bigint DEFAULT 0 NOT NULL,
    updated_by bigint,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.blog_posts OWNER TO postgres;

--
-- Name: blog_posts_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.blog_posts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.blog_posts_id_seq OWNER TO postgres;

--
-- Name: blog_posts_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.blog_posts_id_seq OWNED BY public.blog_posts.id;


--
-- Name: cancellation_requests; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.cancellation_requests (
    id bigint NOT NULL,
    enrollment_id bigint NOT NULL,
    order_id bigint,
    user_id bigint NOT NULL,
    course_id bigint NOT NULL,
    reason text,
    total_sessions integer DEFAULT 1 NOT NULL,
    used_sessions integer DEFAULT 0 NOT NULL,
    paid_amount numeric(12,2) DEFAULT 0 NOT NULL,
    unit_price numeric(12,2) DEFAULT 0 NOT NULL,
    deducted_amount numeric(12,2) DEFAULT 0 NOT NULL,
    refund_amount numeric(12,2) DEFAULT 0 NOT NULL,
    request_status character varying(30) DEFAULT 'PENDING_APPROVAL'::character varying NOT NULL,
    refund_status character varying(30) DEFAULT 'PENDING'::character varying NOT NULL,
    reviewed_by bigint,
    reviewed_at timestamp without time zone,
    review_note text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.cancellation_requests OWNER TO postgres;

--
-- Name: cancellation_requests_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.cancellation_requests_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.cancellation_requests_id_seq OWNER TO postgres;

--
-- Name: cancellation_requests_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.cancellation_requests_id_seq OWNED BY public.cancellation_requests.id;


--
-- Name: channel_tokens; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.channel_tokens (
    id bigint NOT NULL,
    channel character varying(30) NOT NULL,
    access_token text,
    refresh_token text,
    expires_at timestamp without time zone,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.channel_tokens OWNER TO postgres;

--
-- Name: channel_tokens_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.channel_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.channel_tokens_id_seq OWNER TO postgres;

--
-- Name: channel_tokens_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.channel_tokens_id_seq OWNED BY public.channel_tokens.id;


--
-- Name: chat_messages; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.chat_messages (
    id bigint NOT NULL,
    content text NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    intent character varying(50),
    latency_ms integer,
    response_source character varying(30),
    sender character varying(20) NOT NULL,
    session_id bigint NOT NULL,
    suggested_items_json text
);


ALTER TABLE public.chat_messages OWNER TO postgres;

--
-- Name: chat_messages_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.chat_messages ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.chat_messages_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: chat_sessions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.chat_sessions (
    id bigint NOT NULL,
    actor_role character varying(40),
    assistant_mode character varying(20) NOT NULL,
    channel character varying(30) NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    last_message_at timestamp(6) without time zone NOT NULL,
    lead_id bigint,
    message_count integer NOT NULL,
    session_token character varying(64) NOT NULL,
    status character varying(30) NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    user_id bigint,
    visitor_contact character varying(160),
    visitor_name character varying(120),
    external_user_id character varying(120),
    handoff_requested boolean DEFAULT false NOT NULL,
    assigned_staff_id bigint
);


ALTER TABLE public.chat_sessions OWNER TO postgres;

--
-- Name: chat_sessions_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.chat_sessions ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.chat_sessions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: chatbot_faqs; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.chatbot_faqs (
    id bigint NOT NULL,
    action_label character varying(120),
    action_url character varying(255),
    active boolean NOT NULL,
    answer text NOT NULL,
    category character varying(40) NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    keywords character varying(500),
    priority integer NOT NULL,
    question character varying(300) NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL
);


ALTER TABLE public.chatbot_faqs OWNER TO postgres;

--
-- Name: chatbot_faqs_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.chatbot_faqs ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.chatbot_faqs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: class_registrations; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.class_registrations (
    id bigint NOT NULL,
    schedule_id bigint NOT NULL,
    class_id bigint NOT NULL,
    user_id bigint NOT NULL,
    order_code character varying(50),
    amount numeric(12,2) DEFAULT 0 NOT NULL,
    discount_amount numeric(12,2) DEFAULT 0 NOT NULL,
    final_amount numeric(12,2) DEFAULT 0 NOT NULL,
    promotion_code character varying(40),
    payment_method character varying(30),
    payment_status character varying(30) DEFAULT 'UNPAID'::character varying NOT NULL,
    transaction_ref character varying(80),
    proof_note text,
    paid_at timestamp without time zone,
    status character varying(25) DEFAULT 'REGISTERED'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    source_channel character varying(30) DEFAULT 'WEB'::character varying NOT NULL,
    chat_session_id bigint,
    registered_by_user_id bigint,
    reminder_sent_at timestamp without time zone,
    note character varying(300)
);


ALTER TABLE public.class_registrations OWNER TO postgres;

--
-- Name: class_registrations_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.class_registrations_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.class_registrations_id_seq OWNER TO postgres;

--
-- Name: class_registrations_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.class_registrations_id_seq OWNED BY public.class_registrations.id;


--
-- Name: class_schedules; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.class_schedules (
    id bigint NOT NULL,
    class_id bigint NOT NULL,
    instructor_id bigint,
    schedule_date date NOT NULL,
    start_time time without time zone NOT NULL,
    end_time time without time zone NOT NULL,
    location character varying(150) NOT NULL,
    learning_format character varying(40) DEFAULT 'OFFLINE'::character varying NOT NULL,
    capacity integer DEFAULT 20 NOT NULL,
    enrolled_count integer DEFAULT 0 NOT NULL,
    status character varying(20) DEFAULT 'OPEN'::character varying NOT NULL,
    note character varying(300),
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.class_schedules OWNER TO postgres;

--
-- Name: class_schedules_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.class_schedules_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.class_schedules_id_seq OWNER TO postgres;

--
-- Name: class_schedules_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.class_schedules_id_seq OWNED BY public.class_schedules.id;


--
-- Name: course_enrollments; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.course_enrollments (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    course_id bigint NOT NULL,
    order_id bigint,
    activation_code_id bigint,
    grant_source character varying(30) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    granted_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at timestamp without time zone,
    revoked_reason character varying(300),
    progress_percent integer DEFAULT 0 NOT NULL,
    total_sessions integer,
    used_sessions integer DEFAULT 0 NOT NULL
);


ALTER TABLE public.course_enrollments OWNER TO postgres;

--
-- Name: course_enrollments_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.course_enrollments_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.course_enrollments_id_seq OWNER TO postgres;

--
-- Name: course_enrollments_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.course_enrollments_id_seq OWNED BY public.course_enrollments.id;


--
-- Name: course_lessons; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.course_lessons (
    id bigint NOT NULL,
    module_id bigint NOT NULL,
    course_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    content text,
    video_url character varying(500),
    duration_seconds integer DEFAULT 600 NOT NULL,
    sort_order integer DEFAULT 1 NOT NULL,
    preview_free boolean DEFAULT false NOT NULL,
    status character varying(25) DEFAULT 'PUBLISHED'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.course_lessons OWNER TO postgres;

--
-- Name: course_lessons_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.course_lessons_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.course_lessons_id_seq OWNER TO postgres;

--
-- Name: course_lessons_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.course_lessons_id_seq OWNED BY public.course_lessons.id;


--
-- Name: course_modules; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.course_modules (
    id bigint NOT NULL,
    course_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    sort_order integer DEFAULT 1 NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.course_modules OWNER TO postgres;

--
-- Name: course_modules_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.course_modules_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.course_modules_id_seq OWNER TO postgres;

--
-- Name: course_modules_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.course_modules_id_seq OWNED BY public.course_modules.id;


--
-- Name: course_reviews; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.course_reviews (
    id bigint NOT NULL,
    course_id bigint NOT NULL,
    user_id bigint NOT NULL,
    rating smallint NOT NULL,
    comment text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT course_reviews_rating_check CHECK (((rating >= 1) AND (rating <= 5)))
);


ALTER TABLE public.course_reviews OWNER TO postgres;

--
-- Name: course_reviews_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.course_reviews_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.course_reviews_id_seq OWNER TO postgres;

--
-- Name: course_reviews_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.course_reviews_id_seq OWNED BY public.course_reviews.id;


--
-- Name: email_logs; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.email_logs (
    id bigint NOT NULL,
    recipient_email character varying(150) NOT NULL,
    subject character varying(200) NOT NULL,
    body text NOT NULL,
    email_type character varying(40) NOT NULL,
    status character varying(25) DEFAULT 'LOGGED'::character varying NOT NULL,
    error_message character varying(500),
    sent_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.email_logs OWNER TO postgres;

--
-- Name: email_logs_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.email_logs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.email_logs_id_seq OWNER TO postgres;

--
-- Name: email_logs_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.email_logs_id_seq OWNED BY public.email_logs.id;


--
-- Name: instructors; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.instructors (
    id bigint NOT NULL,
    user_id bigint,
    full_name character varying(120) NOT NULL,
    title character varying(120),
    level character varying(60),
    specialty character varying(200) NOT NULL,
    experience_years integer DEFAULT 1 NOT NULL,
    bio text,
    avatar_url character varying(500),
    active boolean DEFAULT true NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.instructors OWNER TO postgres;

--
-- Name: instructors_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.instructors_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.instructors_id_seq OWNER TO postgres;

--
-- Name: instructors_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.instructors_id_seq OWNED BY public.instructors.id;


--
-- Name: leads; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.leads (
    id bigint NOT NULL,
    lead_type character varying(30) NOT NULL,
    full_name character varying(120) NOT NULL,
    email character varying(150),
    phone character varying(25),
    interest character varying(200),
    message text,
    source character varying(80) DEFAULT 'WEBSITE'::character varying NOT NULL,
    consent_given boolean DEFAULT true NOT NULL,
    status character varying(25) DEFAULT 'NEW'::character varying NOT NULL,
    delivery_status character varying(25) DEFAULT 'NOT_APPLICABLE'::character varying NOT NULL,
    assigned_to bigint,
    care_notes text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.leads OWNER TO postgres;

--
-- Name: leads_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.leads_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.leads_id_seq OWNER TO postgres;

--
-- Name: leads_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.leads_id_seq OWNED BY public.leads.id;


--
-- Name: lesson_progress; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.lesson_progress (
    id bigint NOT NULL,
    enrollment_id bigint NOT NULL,
    user_id bigint NOT NULL,
    lesson_id bigint NOT NULL,
    watched_seconds integer DEFAULT 0 NOT NULL,
    completed boolean DEFAULT false NOT NULL,
    last_watched_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.lesson_progress OWNER TO postgres;

--
-- Name: lesson_progress_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.lesson_progress_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.lesson_progress_id_seq OWNER TO postgres;

--
-- Name: lesson_progress_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.lesson_progress_id_seq OWNED BY public.lesson_progress.id;


--
-- Name: notifications; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.notifications (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    type character varying(30) NOT NULL,
    title character varying(160) NOT NULL,
    message text NOT NULL,
    is_read boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.notifications OWNER TO postgres;

--
-- Name: notifications_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.notifications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.notifications_id_seq OWNER TO postgres;

--
-- Name: notifications_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.notifications_id_seq OWNED BY public.notifications.id;


--
-- Name: online_courses; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.online_courses (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    slug character varying(160) NOT NULL,
    title character varying(200) NOT NULL,
    category character varying(50) NOT NULL,
    instructor_id bigint,
    summary text,
    description text,
    thumbnail_url character varying(500),
    intro_video_url character varying(500),
    price numeric(12,2),
    sale_price numeric(12,2),
    contact_for_price boolean DEFAULT false NOT NULL,
    access_type character varying(20) DEFAULT 'LIFETIME'::character varying NOT NULL,
    access_duration_days integer,
    status character varying(25) DEFAULT 'DRAFT'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.online_courses OWNER TO postgres;

--
-- Name: online_courses_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.online_courses_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.online_courses_id_seq OWNER TO postgres;

--
-- Name: online_courses_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.online_courses_id_seq OWNED BY public.online_courses.id;


--
-- Name: orders; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.orders (
    id bigint NOT NULL,
    order_code character varying(50) NOT NULL,
    user_id bigint NOT NULL,
    course_id bigint NOT NULL,
    course_title_snapshot character varying(200) NOT NULL,
    original_price_snapshot numeric(12,2) NOT NULL,
    effective_price_snapshot numeric(12,2) NOT NULL,
    discount_amount numeric(12,2) DEFAULT 0 NOT NULL,
    final_amount numeric(12,2) NOT NULL,
    promotion_code character varying(40),
    payment_method character varying(30),
    status character varying(30) DEFAULT 'PENDING'::character varying NOT NULL,
    note character varying(400),
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.orders OWNER TO postgres;

--
-- Name: orders_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.orders_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.orders_id_seq OWNER TO postgres;

--
-- Name: orders_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.orders_id_seq OWNED BY public.orders.id;


--
-- Name: payments; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.payments (
    id bigint NOT NULL,
    order_id bigint NOT NULL,
    user_id bigint NOT NULL,
    amount numeric(12,2) NOT NULL,
    method character varying(30) NOT NULL,
    status character varying(30) DEFAULT 'PENDING'::character varying NOT NULL,
    transaction_ref character varying(120),
    transfer_content character varying(150),
    proof_note character varying(500),
    proof_url character varying(500),
    duplicate_flagged boolean DEFAULT false NOT NULL,
    verified_by bigint,
    verified_at timestamp without time zone,
    verification_note character varying(500),
    paid_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.payments OWNER TO postgres;

--
-- Name: payments_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.payments_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.payments_id_seq OWNER TO postgres;

--
-- Name: payments_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.payments_id_seq OWNED BY public.payments.id;


--
-- Name: permissions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.permissions (
    id bigint NOT NULL,
    code character varying(80) NOT NULL,
    description character varying(255)
);


ALTER TABLE public.permissions OWNER TO postgres;

--
-- Name: permissions_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.permissions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.permissions_id_seq OWNER TO postgres;

--
-- Name: permissions_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.permissions_id_seq OWNED BY public.permissions.id;


--
-- Name: promotions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.promotions (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    title character varying(160) NOT NULL,
    description text,
    discount_type character varying(20) DEFAULT 'PERCENT'::character varying NOT NULL,
    discount_value numeric(12,2) NOT NULL,
    min_order_amount numeric(12,2) DEFAULT 0 NOT NULL,
    max_uses integer,
    used_count integer DEFAULT 0 NOT NULL,
    applicable_course_id bigint,
    valid_from date NOT NULL,
    valid_until date NOT NULL,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.promotions OWNER TO postgres;

--
-- Name: promotions_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.promotions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.promotions_id_seq OWNER TO postgres;

--
-- Name: promotions_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.promotions_id_seq OWNED BY public.promotions.id;


--
-- Name: revoked_tokens; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.revoked_tokens (
    id bigint NOT NULL,
    token_hash character varying(64) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    revoked_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.revoked_tokens OWNER TO postgres;

--
-- Name: revoked_tokens_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.revoked_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.revoked_tokens_id_seq OWNER TO postgres;

--
-- Name: revoked_tokens_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.revoked_tokens_id_seq OWNED BY public.revoked_tokens.id;


--
-- Name: role_permissions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.role_permissions (
    role_id bigint NOT NULL,
    permission_id bigint NOT NULL
);


ALTER TABLE public.role_permissions OWNER TO postgres;

--
-- Name: roles; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.roles (
    id bigint NOT NULL,
    code character varying(30) NOT NULL,
    name character varying(100) NOT NULL,
    description character varying(255)
);


ALTER TABLE public.roles OWNER TO postgres;

--
-- Name: roles_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.roles_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.roles_id_seq OWNER TO postgres;

--
-- Name: roles_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.roles_id_seq OWNED BY public.roles.id;


--
-- Name: site_contents; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.site_contents (
    id bigint NOT NULL,
    page_key character varying(80) NOT NULL,
    section_type character varying(40) NOT NULL,
    title character varying(200) NOT NULL,
    summary text,
    content text NOT NULL,
    media_url character varying(500),
    extra_metadata text,
    status character varying(20) DEFAULT 'DRAFT'::character varying NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    updated_by bigint,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.site_contents OWNER TO postgres;

--
-- Name: site_contents_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.site_contents_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.site_contents_id_seq OWNER TO postgres;

--
-- Name: site_contents_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.site_contents_id_seq OWNED BY public.site_contents.id;


--
-- Name: social_channel_links; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.social_channel_links (
    id bigint NOT NULL,
    config_key character varying(40) NOT NULL,
    facebook_url character varying(500),
    zalo_url character varying(500),
    facebook_label character varying(120),
    zalo_label character varying(120),
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.social_channel_links OWNER TO postgres;

--
-- Name: social_channel_links_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.social_channel_links_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.social_channel_links_id_seq OWNER TO postgres;

--
-- Name: social_channel_links_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.social_channel_links_id_seq OWNED BY public.social_channel_links.id;


--
-- Name: users; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.users (
    id bigint NOT NULL,
    full_name character varying(120) NOT NULL,
    email character varying(150) NOT NULL,
    password_hash character varying(255) NOT NULL,
    phone character varying(20),
    avatar_url character varying(500),
    role_id bigint NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    failed_login_attempts integer DEFAULT 0 NOT NULL,
    locked_until timestamp without time zone,
    reset_token character varying(100),
    reset_expires timestamp without time zone,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.users OWNER TO postgres;

--
-- Name: users_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.users_id_seq OWNER TO postgres;

--
-- Name: users_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.users_id_seq OWNED BY public.users.id;


--
-- Name: vw_confirmed_revenue_by_course; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.vw_confirmed_revenue_by_course AS
 SELECT course_id,
    course_title_snapshot AS course_title,
    count(
        CASE
            WHEN ((status)::text = ANY ((ARRAY['PAID'::character varying, 'COMPLETED'::character varying])::text[])) THEN 1
            ELSE NULL::integer
        END) AS confirmed_orders,
    COALESCE(sum(
        CASE
            WHEN ((status)::text = ANY ((ARRAY['PAID'::character varying, 'COMPLETED'::character varying])::text[])) THEN final_amount
            ELSE (0)::numeric
        END), (0)::numeric) AS confirmed_revenue,
    count(
        CASE
            WHEN ((status)::text = ANY ((ARRAY['CANCELLED'::character varying, 'REFUNDED'::character varying])::text[])) THEN 1
            ELSE NULL::integer
        END) AS cancelled_or_refunded_orders,
    COALESCE(sum(
        CASE
            WHEN ((status)::text = 'REFUNDED'::text) THEN final_amount
            ELSE (0)::numeric
        END), (0)::numeric) AS refunded_amount
   FROM public.orders o
  GROUP BY course_id, course_title_snapshot;


ALTER VIEW public.vw_confirmed_revenue_by_course OWNER TO postgres;

--
-- Name: yoga_classes; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.yoga_classes (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    name character varying(160) NOT NULL,
    category character varying(60) NOT NULL,
    level character varying(40) NOT NULL,
    target_audience character varying(255),
    learning_format character varying(40) DEFAULT 'OFFLINE'::character varying NOT NULL,
    duration_minutes integer DEFAULT 60 NOT NULL,
    fee numeric(12,2),
    contact_for_price boolean DEFAULT false NOT NULL,
    description text,
    content text,
    instructor_id bigint,
    publish_status character varying(30) DEFAULT 'PUBLISHED'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.yoga_classes OWNER TO postgres;

--
-- Name: yoga_classes_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.yoga_classes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.yoga_classes_id_seq OWNER TO postgres;

--
-- Name: yoga_classes_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.yoga_classes_id_seq OWNED BY public.yoga_classes.id;


--
-- Name: activation_codes id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_codes ALTER COLUMN id SET DEFAULT nextval('public.activation_codes_id_seq'::regclass);


--
-- Name: audit_logs id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.audit_logs ALTER COLUMN id SET DEFAULT nextval('public.audit_logs_id_seq'::regclass);


--
-- Name: blog_posts id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.blog_posts ALTER COLUMN id SET DEFAULT nextval('public.blog_posts_id_seq'::regclass);


--
-- Name: cancellation_requests id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests ALTER COLUMN id SET DEFAULT nextval('public.cancellation_requests_id_seq'::regclass);


--
-- Name: channel_tokens id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.channel_tokens ALTER COLUMN id SET DEFAULT nextval('public.channel_tokens_id_seq'::regclass);


--
-- Name: class_registrations id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations ALTER COLUMN id SET DEFAULT nextval('public.class_registrations_id_seq'::regclass);


--
-- Name: class_schedules id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_schedules ALTER COLUMN id SET DEFAULT nextval('public.class_schedules_id_seq'::regclass);


--
-- Name: course_enrollments id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments ALTER COLUMN id SET DEFAULT nextval('public.course_enrollments_id_seq'::regclass);


--
-- Name: course_lessons id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_lessons ALTER COLUMN id SET DEFAULT nextval('public.course_lessons_id_seq'::regclass);


--
-- Name: course_modules id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_modules ALTER COLUMN id SET DEFAULT nextval('public.course_modules_id_seq'::regclass);


--
-- Name: course_reviews id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_reviews ALTER COLUMN id SET DEFAULT nextval('public.course_reviews_id_seq'::regclass);


--
-- Name: email_logs id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.email_logs ALTER COLUMN id SET DEFAULT nextval('public.email_logs_id_seq'::regclass);


--
-- Name: instructors id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.instructors ALTER COLUMN id SET DEFAULT nextval('public.instructors_id_seq'::regclass);


--
-- Name: leads id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.leads ALTER COLUMN id SET DEFAULT nextval('public.leads_id_seq'::regclass);


--
-- Name: lesson_progress id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress ALTER COLUMN id SET DEFAULT nextval('public.lesson_progress_id_seq'::regclass);


--
-- Name: notifications id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.notifications ALTER COLUMN id SET DEFAULT nextval('public.notifications_id_seq'::regclass);


--
-- Name: online_courses id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.online_courses ALTER COLUMN id SET DEFAULT nextval('public.online_courses_id_seq'::regclass);


--
-- Name: orders id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders ALTER COLUMN id SET DEFAULT nextval('public.orders_id_seq'::regclass);


--
-- Name: payments id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments ALTER COLUMN id SET DEFAULT nextval('public.payments_id_seq'::regclass);


--
-- Name: permissions id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.permissions ALTER COLUMN id SET DEFAULT nextval('public.permissions_id_seq'::regclass);


--
-- Name: promotions id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.promotions ALTER COLUMN id SET DEFAULT nextval('public.promotions_id_seq'::regclass);


--
-- Name: revoked_tokens id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.revoked_tokens ALTER COLUMN id SET DEFAULT nextval('public.revoked_tokens_id_seq'::regclass);


--
-- Name: roles id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.roles ALTER COLUMN id SET DEFAULT nextval('public.roles_id_seq'::regclass);


--
-- Name: site_contents id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.site_contents ALTER COLUMN id SET DEFAULT nextval('public.site_contents_id_seq'::regclass);


--
-- Name: social_channel_links id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.social_channel_links ALTER COLUMN id SET DEFAULT nextval('public.social_channel_links_id_seq'::regclass);


--
-- Name: users id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users ALTER COLUMN id SET DEFAULT nextval('public.users_id_seq'::regclass);


--
-- Name: yoga_classes id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.yoga_classes ALTER COLUMN id SET DEFAULT nextval('public.yoga_classes_id_seq'::regclass);


--
-- Data for Name: activation_codes; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.activation_codes VALUES (1, 'ACT-THERAPY-2026', 2, 5, 0, '2027-03-27 08:11:19.500986', true, 1, '2026-12-27 08:11:19.500986');
INSERT INTO public.activation_codes VALUES (2, 'ACT-EXPIRED-2025', 1, 1, 0, '2026-12-26 08:11:19.503885', true, 1, '2026-12-27 08:11:19.503885');


--
-- Data for Name: audit_logs; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.audit_logs VALUES (1, 1, 'admin@yogadaily.vn', 'ADMIN', 'STAFF_REGISTER_CLASS', 'CLASS_REGISTRATION', '1', 'Đăng ký lớp #CLS-BASIC cho hv.0909888777@zenflow.vn từ kênh MESSENGER', '2026-12-27 09:58:39.936031');
INSERT INTO public.audit_logs VALUES (2, 1, 'admin@yogadaily.vn', 'ADMIN', 'STAFF_SWITCH_SCHEDULE', 'CLASS_REGISTRATION', '1', 'Đổi lịch #CLS-ORD-20261227-01B66D từ #1 sang #2', '2026-12-27 09:59:20.157873');
INSERT INTO public.audit_logs VALUES (3, 1, 'admin@yogadaily.vn', 'ADMIN', 'STAFF_CANCEL_REGISTRATION', 'CLASS_REGISTRATION', '1', 'Hủy đăng ký #CLS-ORD-20261227-01B66D | Lý do: Kiểm thử hoàn tất - hoàn lại chỗ trống', '2026-12-27 09:59:38.571249');


--
-- Data for Name: blog_posts; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.blog_posts VALUES (1, '5-tu-the-yoga-buoi-sang', '5 Tư thế Yoga Buổi sáng Đánh thức Năng lượng', 'BLOG_YOGA', 'Chỉ cần 10 phút mỗi sáng để cơ thể dẻo dai và tinh thần tỉnh táo.', 'Hướng dẫn chi tiết 5 tư thế: Mèo-Bò, Chó Úp Mặt, Rắn Hổ Mang, Em Bé và Chiến Binh I...', 'https://cdn.yogadaily.vn/blog/morning.jpg', NULL, NULL, 'HLV Nguyễn Minh Anh', 'PUBLISHED', '2026-12-26 08:11:19.354909', 0, NULL, '2026-12-27 08:11:19.354909', '2026-12-27 08:11:19.354909');
INSERT INTO public.blog_posts VALUES (2, 'video-huong-dan-tho-bung', 'Video Hướng dẫn Kỹ thuật Thở Bụng Chuẩn', 'VIDEO_PUBLIC', 'Video công khai giúp người mới làm chủ hơi thở trong Yoga.', 'Hít sâu căng tròn bụng, thở ra nhẹ nhàng hóp bụng lại để kích hoạt hệ thần kinh thư giãn.', 'https://cdn.yogadaily.vn/blog/breathing.jpg', 'https://youtube.com/watch?v=demo-breathing', NULL, 'HLV Phạm Thu Hà', 'PUBLISHED', '2026-12-26 08:11:19.359477', 0, NULL, '2026-12-27 08:11:19.359477', '2026-12-27 08:11:19.359477');
INSERT INTO public.blog_posts VALUES (3, 'bai-nhap-chua-xuat-ban', 'Bài viết Nháp Chưa Công khai', 'NEWS', 'Bản nháp nội bộ.', 'Nội dung đang chờ biên tập viên duyệt xuất bản.', NULL, NULL, NULL, 'Biên tập Nội dung', 'DRAFT', NULL, 0, NULL, '2026-12-27 08:11:19.362506', '2026-12-27 08:11:19.362506');


--
-- Data for Name: cancellation_requests; Type: TABLE DATA; Schema: public; Owner: postgres
--



--
-- Data for Name: channel_tokens; Type: TABLE DATA; Schema: public; Owner: postgres
--



--
-- Data for Name: chat_messages; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.chat_messages VALUES (1, 'Lịch học tuần này', '2026-12-27 08:11:58.243571', NULL, 0, NULL, 'USER', 1, NULL);
INSERT INTO public.chat_messages VALUES (2, '📅 **Lịch tập trực tiếp sắp diễn ra (14 ngày tới):**
- **Yoga Cơ bản cho Người mới** | 28/12/2026 (07:00–08:00) | Cơ sở Quận 1 - Phòng Sen • Còn 8 chỗ
- **Yoga Trị liệu Cột sống & Vai Gáy** | 29/12/2026 (18:00–19:15) | Cơ sở Quận 1 - Phòng Bình An • Còn 0 chỗ
- **Đào tạo HLV Yoga Chuyên nghiệp 200h** | 01/01/2027 (08:30–11:30) | Cơ sở Quận 3 - Hội trường Lớn • Còn 15 chỗ', '2026-12-27 08:11:59.083429', 'SCHEDULES', 836, 'DB_KNOWLEDGE_ENGINE', 'BOT', 1, '[{"type":"SCHEDULE","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"28/12/2026 • 07:00 • Cơ sở Quận 1 - Phòng Sen","priceDisplay":"Còn 8 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":2,"title":"Yoga Trị liệu Cột sống & Vai Gáy","subtitle":"29/12/2026 • 18:00 • Cơ sở Quận 1 - Phòng Bình An","priceDisplay":"Còn 0 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":3,"title":"Đào tạo HLV Yoga Chuyên nghiệp 200h","subtitle":"01/01/2027 • 08:30 • Cơ sở Quận 3 - Hội trường Lớn","priceDisplay":"Còn 15 chỗ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (3, 'Tư vấn cho mình lớp Yoga cơ bản và học phí hiện tại?', '2026-12-27 08:12:04.399869', NULL, 0, NULL, 'USER', 1, NULL);
INSERT INTO public.chat_messages VALUES (4, '🧘 **Các lớp Yoga trực tiếp phù hợp dành cho bạn:**
- **Yoga Cơ bản cho Người mới** (Trình độ: BEGINNER, 60 phút) — 1.200.000đ

Bạn muốn xem lịch khai giảng gần nhất hay để lại SĐT để tư vấn viên xếp lớp phù hợp?', '2026-12-27 08:12:04.51667', 'CLASSES', 114, 'DB_KNOWLEDGE_ENGINE', 'BOT', 1, '[{"type":"CLASS","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"BEGINNER • 60 phút","priceDisplay":"1.200.000đ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (5, 'Xem lớp Yoga trực tiếp', '2026-12-27 08:12:45.067262', NULL, 0, NULL, 'USER', 1, NULL);
INSERT INTO public.chat_messages VALUES (6, '🧘 **Các lớp Yoga trực tiếp phù hợp dành cho bạn:**
- **Yoga Cơ bản cho Người mới** (Trình độ: BEGINNER, 60 phút) — 1.200.000đ
- **Yoga Trị liệu Cột sống & Vai Gáy** (Trình độ: ALL_LEVELS, 75 phút) — 1.800.000đ
- **Đào tạo HLV Yoga Chuyên nghiệp 200h** (Trình độ: ADVANCED, 180 phút) — Liên hệ tư vấn

Bạn muốn xem lịch khai giảng gần nhất hay để lại SĐT để tư vấn viên xếp lớp phù hợp?', '2026-12-27 08:12:45.327858', 'CLASSES', 259, 'DB_KNOWLEDGE_ENGINE', 'BOT', 1, '[{"type":"CLASS","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"BEGINNER • 60 phút","priceDisplay":"1.200.000đ","url":"classes.html"},{"type":"CLASS","id":2,"title":"Yoga Trị liệu Cột sống & Vai Gáy","subtitle":"ALL_LEVELS • 75 phút","priceDisplay":"1.800.000đ","url":"classes.html"},{"type":"CLASS","id":3,"title":"Đào tạo HLV Yoga Chuyên nghiệp 200h","subtitle":"ADVANCED • 180 phút","priceDisplay":"Liên hệ tư vấn","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (7, 'Trung tam co lop Yoga nao cho nguoi moi khong?', '2026-12-27 08:58:11.5778', NULL, 0, NULL, 'USER', 2, NULL);
INSERT INTO public.chat_messages VALUES (8, 'Chào bạn, tại ZenflowYOGA chúng tôi có lớp dành riêng cho người mới:

* **Yoga Cơ bản cho Người mới** (Mã: CLS-BASIC)
  * **Hình thức:** Offline
  * **Học phí:** 1.200.000đ
  * **Lịch học gần nhất:** Ngày 28/12/2026 từ 07:00 - 08:00 tại Cơ sở Quận 1 - Phòng Sen.
* Ngoài ra, chúng tôi còn có **Yoga Cơ bản Tại nhà 30 Ngày** (Mã: ONL-BASIC-01, Giá: 690.000đ) nếu bạn muốn học trực tuyến.

Bạn có muốn đăng ký lớp học này không? Hãy để lại **SĐT hoặc Email**, tư vấn viên của ZenflowYOGA sẽ liên hệ hỗ trợ bạn ngay nhé!', '2026-12-27 08:58:13.345664', 'CLASSES', 1761, 'GEMINI_AI', 'BOT', 2, '[{"type":"CLASS","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"BEGINNER • 60 phút","priceDisplay":"1.200.000đ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (9, 'Trung tam co lop Yoga nao cho nguoi moi khong?', '2026-12-27 08:58:50.480809', NULL, 0, NULL, 'USER', 3, NULL);
INSERT INTO public.chat_messages VALUES (10, 'Chào bạn, tại ZenflowYOGA chúng tôi có lớp dành riêng cho người mới:

* **Yoga Cơ bản cho Người mới** (Mã: CLS-BASIC, Hình thức: OFFLINE, Học phí: 1.200.000đ)
  * Lịch học gần nhất: Ngày 28/12/2026 (07:00-08:00) tại Cơ sở Quận 1 - Phòng Sen.
* **Yoga Cơ bản Tại nhà 30 Ngày** (Mã: ONL-OS-BASIC-01 / ONL-BASIC-01, Hình thức: ONLINE, Giá: 690.000đ)

Bạn có thể để lại SĐT hoặc Email để tư vấn viên liên hệ hỗ trợ bạn đăng ký lớp phù hợp nhất nhé!', '2026-12-27 08:58:51.802412', 'CLASSES', 1319, 'GEMINI_AI', 'BOT', 3, '[{"type":"CLASS","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"BEGINNER • 60 phút","priceDisplay":"1.200.000đ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (11, 'Lịch học tuần này', '2026-12-27 08:59:40.268808', NULL, 0, NULL, 'USER', 4, NULL);
INSERT INTO public.chat_messages VALUES (12, 'Chào bạn Trần Ngọc Mai! Lịch học trực tiếp sắp tới tại trung tâm ZenflowYOGA trong 14 ngày tới như sau:

* **Yoga Cơ bản cho Người mới**
  - Thời gian: 28/12/2026 | 07:00 - 08:00
  - Địa điểm: Cơ sở Quận 1 - Phòng Sen (Còn 20 chỗ)

* **Yoga Trị liệu Cột sống & Vai Gáy**
  - Thời gian: 29/12/2026 | 18:00 - 19:15
  - Địa điểm: Cơ sở Quận 1 - Phòng Bình An (Còn 15 chỗ)

* **Đào tạo HLV Yoga Chuyên nghiệp 200h**
  - Thời gian: 01/01/2027 | 08:30 - 11:30
  - Địa điểm: Cơ sở Quận 3 - Hội trường Lớn (Còn 25 chỗ)

Bên cạnh đó, bạn cũng đang sở hữu khóa học **Yoga Cơ bản Tại nhà 30 Ngày** (hình thức online), bạn có thể chủ động luyện tập bất cứ lúc nào nhé! 

Nếu bạn cần tư vấn chi tiết hơn hoặc đăng ký lớp, vui lòng để lại số điện thoại hoặc liên hệ Hotline **1900 6868**. Chúc bạn có những giờ tập luyện thư giãn và tràn đầy năng lượng!', '2026-12-27 08:59:41.939338', 'SCHEDULES', 1668, 'GEMINI_AI', 'BOT', 4, '[{"type":"SCHEDULE","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"28/12/2026 • 07:00 • Cơ sở Quận 1 - Phòng Sen","priceDisplay":"Còn 20 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":2,"title":"Yoga Trị liệu Cột sống & Vai Gáy","subtitle":"29/12/2026 • 18:00 • Cơ sở Quận 1 - Phòng Bình An","priceDisplay":"Còn 15 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":3,"title":"Đào tạo HLV Yoga Chuyên nghiệp 200h","subtitle":"01/01/2027 • 08:30 • Cơ sở Quận 3 - Hội trường Lớn","priceDisplay":"Còn 25 chỗ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (13, 'Tóm tắt doanh thu hôm nay', '2026-12-27 09:00:17.354543', NULL, 0, NULL, 'USER', 5, NULL);
INSERT INTO public.chat_messages VALUES (14, 'Chào bạn, dưới đây là tóm tắt số liệu tài chính và đơn hàng của hệ thống ZenflowYOGA:

- **Doanh thu đã xác nhận (PAID/COMPLETED):** 690.000đ
- **Đơn hủy tách riêng:** 1 đơn (690.000đ)
- **Đơn hoàn tiền tách riêng:** 0 đơn (0đ)
- **Đơn đang chờ thanh toán / chờ kế toán đối soát:** 1 đơn
  + Mã đơn: ORD-SEED-002 | Khóa học: Yoga Giảm cân & Săn chắc 21 Ngày | Giá trị: 1.190.000đ | Trạng thái: AWAITING_VERIFICATION', '2026-12-27 09:00:18.518124', 'ADMIN_REVENUE', 1161, 'GEMINI_AI', 'BOT', 5, '[{"type":"ADMIN_TAB","id":null,"title":"Mở tab Báo cáo Tổng hợp","subtitle":"Lọc theo kỳ và xuất CSV","priceDisplay":null,"url":"admin.html"}]');
INSERT INTO public.chat_messages VALUES (15, 'Lịch học tuần này', '2026-12-27 09:00:38.319445', NULL, 0, NULL, 'USER', 6, NULL);
INSERT INTO public.chat_messages VALUES (16, 'Chào bạn, dưới đây là lịch học trực tiếp trong thời gian tới tại ZenflowYOGA:

* **Yoga Cơ bản cho Người mới**
  * Thời gian: 07:00 - 08:00, ngày 28/12/2026
  * Địa điểm: Cơ sở Quận 1 - Phòng Sen (Còn 20/20 chỗ)

* **Yoga Trị liệu Cột sống & Vai Gáy**
  * Thời gian: 18:00 - 19:15, ngày 29/12/2026
  * Địa điểm: Cơ sở Quận 1 - Phòng Bình An (Còn 15/15 chỗ)

* **Đào tạo HLV Yoga Chuyên nghiệp 200h**
  * Thời gian: 08:30 - 11:30, ngày 01/01/2027
  * Địa điểm: Cơ sở Quận 3 - Hội trường Lớn (Còn 25/25 chỗ)

Bạn muốn đăng ký tham gia lớp học nào? Hãy để lại SĐT hoặc Email để tư vấn viên hỗ trợ bạn giữ chỗ ngay nhé!', '2026-12-27 09:00:39.659063', 'SCHEDULES', 1329, 'GEMINI_AI', 'BOT', 6, '[{"type":"SCHEDULE","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"28/12/2026 • 07:00 • Cơ sở Quận 1 - Phòng Sen","priceDisplay":"Còn 20 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":2,"title":"Yoga Trị liệu Cột sống & Vai Gáy","subtitle":"29/12/2026 • 18:00 • Cơ sở Quận 1 - Phòng Bình An","priceDisplay":"Còn 15 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":3,"title":"Đào tạo HLV Yoga Chuyên nghiệp 200h","subtitle":"01/01/2027 • 08:30 • Cơ sở Quận 3 - Hội trường Lớn","priceDisplay":"Còn 25 chỗ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (17, 'Xem lớp Yoga trực tiếp', '2026-12-27 09:02:16.150535', NULL, 0, NULL, 'USER', 6, NULL);
INSERT INTO public.chat_messages VALUES (18, 'Chào bạn, dưới đây là danh sách các lớp học Yoga trực tiếp đang mở tại ZenflowYOGA:

* **Yoga Cơ bản cho Người mới**
  * Học phí: 1.200.000đ | Hình thức: Offline
  * Lịch học: 07:00 - 08:00, Ngày 28/12/2026 tại Cơ sở Quận 1 - Phòng Sen (Còn 20/20 chỗ)

* **Yoga Trị liệu Cột sống & Vai Gáy**
  * Học phí: 1.800.000đ | Hình thức: Offline
  * Lịch học: 18:00 - 19:15, Ngày 29/12/2026 tại Cơ sở Quận 1 - Phòng Bình An (Còn 15/15 chỗ)

* **Đào tạo HLV Yoga Chuyên nghiệp 200h**
  * Học phí: Liên hệ tư vấn | Hình thức: Hybrid
  * Lịch học: 08:30 - 11:30, Ngày 01/01/2027 tại Cơ sở Quận 3 - Hội trường Lớn (Còn 25/25 chỗ)

Bạn muốn đăng ký lớp nào hoặc cần tư vấn thêm, hãy để lại số điện thoại hoặc email để tư vấn viên liên hệ hỗ trợ bạn ngay nhé!', '2026-12-27 09:02:17.671791', 'CLASSES', 1519, 'GEMINI_AI', 'BOT', 6, '[{"type":"CLASS","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"BEGINNER • 60 phút","priceDisplay":"1.200.000đ","url":"classes.html"},{"type":"CLASS","id":2,"title":"Yoga Trị liệu Cột sống & Vai Gáy","subtitle":"ALL_LEVELS • 75 phút","priceDisplay":"1.800.000đ","url":"classes.html"},{"type":"CLASS","id":3,"title":"Đào tạo HLV Yoga Chuyên nghiệp 200h","subtitle":"ADVANCED • 180 phút","priceDisplay":"Liên hệ tư vấn","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (19, 'Cho mình hỏi lịch lớp Yoga tuần này?', '2026-12-27 09:56:35.255866', NULL, 0, NULL, 'USER', 7, NULL);
INSERT INTO public.chat_messages VALUES (20, 'Chào bạn, gửi bạn lịch các lớp Yoga trực tiếp sắp tới tại ZenflowYOGA nhé:

- **Yoga Cơ bản cho Người mới**
  - Thời gian: 28/12/2026 | 07:00 - 08:00
  - Địa điểm: Cơ sở Quận 1 - Phòng Sen (Còn 20/20 chỗ)
- **Yoga Trị liệu Cột sống & Vai Gáy**
  - Thời gian: 29/12/2026 | 18:00 - 19:15
  - Địa điểm: Cơ sở Quận 1 - Phòng Bình An (Còn 15/15 chỗ)
- **Đào tạo HLV Yoga Chuyên nghiệp 200h**
  - Thời gian: 01/01/2027 | 08:30 - 11:30
  - Địa điểm: Cơ sở Quận 3 - Hội trường Lớn (Còn 25/25 chỗ)

Bạn muốn đăng ký tham gia lớp nào, hãy để lại SĐT hoặc Email để tư vấn viên hỗ trợ bạn giữ chỗ ngay nhé! 🧘‍♀️', '2026-12-27 09:56:37.189314', 'SCHEDULES', 1918, 'GEMINI_AI', 'BOT', 7, '[{"type":"SCHEDULE","id":1,"title":"Yoga Cơ bản cho Người mới","subtitle":"28/12/2026 • 07:00 • Cơ sở Quận 1 - Phòng Sen","priceDisplay":"Còn 20 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":2,"title":"Yoga Trị liệu Cột sống & Vai Gáy","subtitle":"29/12/2026 • 18:00 • Cơ sở Quận 1 - Phòng Bình An","priceDisplay":"Còn 15 chỗ","url":"classes.html"},{"type":"SCHEDULE","id":3,"title":"Đào tạo HLV Yoga Chuyên nghiệp 200h","subtitle":"01/01/2027 • 08:30 • Cơ sở Quận 3 - Hội trường Lớn","priceDisplay":"Còn 25 chỗ","url":"classes.html"}]');
INSERT INTO public.chat_messages VALUES (21, 'tôi muốn liên hệ bạn qua fb', '2026-12-27 10:20:07.099903', NULL, 0, NULL, 'USER', 8, NULL);
INSERT INTO public.chat_messages VALUES (22, 'Chào bạn, 

Hiện tại dữ liệu công khai của trung tâm ZenflowYOGA không có thông tin về trang Facebook. Bạn có thể liên hệ với chúng tôi qua các kênh chính thức sau:
* **Hotline:** 1900 6868
* **Email:** support@yogadaily.vn
* **Địa chỉ:** 123 Nguyễn Đình Chiểu, Quận 3, TP.HCM
* **Giờ làm việc:** 06:00 - 21:00 hằng ngày

Nếu bạn cần tư vấn chi tiết hơn, hãy để lại **SĐT hoặc Email** tại đây để tư vấn viên của chúng tôi liên hệ hỗ trợ bạn ngay nhé!', '2026-12-27 10:20:08.524793', 'CONTACT', 1420, 'GEMINI_AI', 'BOT', 8, '[{"type":"PAGE","id":null,"title":"Trang Giới thiệu & Liên hệ","subtitle":"Gửi biểu mẫu liên hệ hoặc xem bản đồ","priceDisplay":null,"url":"about.html#contact"}]');
INSERT INTO public.chat_messages VALUES (23, 'còn zalo ?', '2026-12-27 10:20:18.245628', NULL, 0, NULL, 'USER', 8, NULL);
INSERT INTO public.chat_messages VALUES (24, 'Chào bạn, 

Hiện tại dữ liệu công khai của trung tâm ZenflowYOGA không có thông tin liên hệ qua Zalo. Bạn có thể kết nối với chúng tôi qua các kênh chính thức sau:
* **Hotline:** 1900 6868
* **Email:** support@yogadaily.vn
* **Địa chỉ:** 123 Nguyễn Đình Chiểu, Quận 3, TP.HCM
* **Giờ làm việc:** 06:00 - 21:00 hằng ngày

Bạn vui lòng để lại **SĐT hoặc Email** trong khung chat này để tư vấn viên của chúng tôi liên hệ hỗ trợ bạn nhanh chóng nhé!', '2026-12-27 10:20:19.526492', 'GENERAL', 1278, 'GEMINI_AI', 'BOT', 8, NULL);
INSERT INTO public.chat_messages VALUES (25, 'Cho minh xin link facebook', '2026-12-27 10:27:45.992329', NULL, 0, NULL, 'USER', 9, NULL);
INSERT INTO public.chat_messages VALUES (26, 'Chào bạn, bạn có thể truy cập và nhắn tin trực tiếp qua Facebook chính thức của ZenflowYOGA tại đây nhé: https://www.facebook.com/thanh.phuc.930603

Chúc bạn một ngày nhiều năng lượng! Nếu cần hỗ trợ thêm, bạn cứ nhắn cho mình nhé.', '2026-12-27 10:27:47.797846', 'FAQ', 1799, 'GEMINI_AI', 'BOT', 9, '[{"type":"PAGE","id":7,"title":"Mở Facebook chính thức ↗","subtitle":"Hướng dẫn từ ZenflowYOGA","priceDisplay":null,"url":"https://www.facebook.com/thanh.phuc.930603"}]');
INSERT INTO public.chat_messages VALUES (27, 'tôi muốn liên hệ fb', '2026-12-27 10:30:49.42278', NULL, 0, NULL, 'USER', 10, NULL);
INSERT INTO public.chat_messages VALUES (28, 'Chào bạn, hệ thống ZenflowYOGA hiện ghi nhận các nguồn liên hệ và Lead đang có trên hệ thống bao gồm:
- Tổng số Lead toàn hệ thống: 3
- Lead trạng thái NEW cần chăm sóc (2):
  + Phạm Quỳnh Anh (Nguồn: CONTACT_PAGE, quan tâm: Lớp Yoga Doanh nghiệp)
  + Nguyễn Thảo Vy (Nguồn: WEBSITE_CONSULTATION, quan tâm: Yoga Trị liệu Cổ Vai Gáy)

*Lưu ý:* Ngữ cảnh hiện tại của ADMIN không chứa thông tin về đường link Facebook cụ thể của hệ thống. Bạn vui lòng kiểm tra lại cấu hình kênh truyền thông (CMS/FAQ) hoặc phân quyền liên quan nếu cần thêm thông tin này.', '2026-12-27 10:30:50.876598', 'ADMIN_OVERVIEW', 1450, 'GEMINI_AI', 'BOT', 10, NULL);
INSERT INTO public.chat_messages VALUES (29, 'tôi muốn liên hệ fb', '2026-12-27 10:31:42.78071', NULL, 0, NULL, 'USER', 11, NULL);
INSERT INTO public.chat_messages VALUES (30, 'Dạ, bạn có thể truy cập và nhắn tin trực tiếp qua trang Facebook chính thức của ZenflowYOGA tại đây nhé: 
https://www.facebook.com/thanh.phuc.930603 

Trung tâm luôn sẵn sàng hỗ trợ bạn! 🌸', '2026-12-27 10:31:43.956505', 'FAQ', 1173, 'GEMINI_AI', 'BOT', 11, '[{"type":"PAGE","id":7,"title":"Mở Facebook chính thức ↗","subtitle":"Hướng dẫn từ ZenflowYOGA","priceDisplay":null,"url":"https://www.facebook.com/thanh.phuc.930603"}]');
INSERT INTO public.chat_messages VALUES (31, 'tôi muốn liên hệ qua fb', '2026-12-27 10:31:56.291484', NULL, 0, NULL, 'USER', 10, NULL);
INSERT INTO public.chat_messages VALUES (32, 'Chào bạn, với vai trò ADMIN, hiện hệ thống ZenflowYOGA không lưu trữ đường link Facebook cụ thể trong phạm vi dữ liệu được phân quyền. 

Tuy nhiên, hệ thống hiện ghi nhận các thông tin liên quan đến Lead và kênh truyền thông như sau:
- **Tổng số Lead toàn hệ thống:** 3
- **Lead trạng thái NEW cần chăm sóc (2):**
  + Phạm Quỳnh Anh (Nguồn: CONTACT_PAGE, quan tâm: Lớp Yoga Doanh nghiệp)
  + Nguyễn Thảo Vy (Nguồn: WEBSITE_CONSULTATION, quan tâm: Yoga Trị liệu Cổ Vai Gáy)
- **FAQ đang bật:** 7 bài
- **Bài viết Blog đã xuất bản:** 2 bài

Vui lòng kiểm tra lại cấu hình kênh truyền thông (CMS/FAQ) trên hệ thống nếu bạn cần cập nhật hoặc tìm kiếm thông tin liên kết Facebook.', '2026-12-27 10:31:57.541294', 'ADMIN_OVERVIEW', 1247, 'GEMINI_AI', 'BOT', 10, NULL);


--
-- Data for Name: chat_sessions; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.chat_sessions VALUES (1, 'STUDENT', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 08:11:58.234552', '2026-12-27 08:12:45.330894', NULL, 6, 'e8a798f4-dd81-4eeb-8fc8-dbac9bf4620a', 'OPEN', '2026-12-27 08:12:45.330894', 7, 'student@yogadaily.vn', 'Trần Ngọc Mai', NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (2, 'GUEST', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 08:58:11.538446', '2026-12-27 08:58:13.347677', NULL, 2, '5484ef99-05b6-4ed8-9c5e-0535226b9c50', 'OPEN', '2026-12-27 08:58:13.358202', NULL, NULL, NULL, NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (3, 'GUEST', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 08:58:50.477301', '2026-12-27 08:58:51.804912', NULL, 2, 'dd17882b-7212-4a04-bae6-ec8a9a72e3bd', 'OPEN', '2026-12-27 08:58:51.805413', NULL, NULL, NULL, NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (4, 'STUDENT', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 08:59:40.257027', '2026-12-27 08:59:41.941852', NULL, 2, 'dd0e86a0-4d95-4a0f-bce0-ff2628b0ac45', 'OPEN', '2026-12-27 08:59:41.942851', 7, 'student@yogadaily.vn', 'Trần Ngọc Mai', NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (5, 'ADMIN', 'ADMIN', 'ADMIN_COPILOT', '2026-12-27 09:00:17.348488', '2026-12-27 09:00:18.519622', NULL, 2, '88e7566f-3ece-4e19-ada7-077dd8477729', 'OPEN', '2026-12-27 09:00:18.519622', 1, 'admin@yogadaily.vn', 'Quản trị viên Hệ thống', NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (6, 'ADMIN', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 09:00:38.313865', '2026-12-27 09:02:17.673789', NULL, 4, 'ad39bb74-06a3-4f94-b3a6-7fd97e9c984c', 'OPEN', '2026-12-27 09:02:17.67429', 1, 'admin@yogadaily.vn', 'Quản trị viên Hệ thống', NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (7, 'GUEST', 'CUSTOMER', 'MESSENGER', '2026-12-27 09:56:35.246265', '2026-12-27 09:56:37.191827', NULL, 2, 'b361193d-b619-4498-ae33-daf679d6b5bd', 'OPEN', '2026-12-27 09:56:37.192333', NULL, 'fb-live-check-01', 'Nguyễn Thảo Vy', 'fb-live-check-01', false, NULL);
INSERT INTO public.chat_sessions VALUES (8, 'ADMIN', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 10:20:07.091803', '2026-12-27 10:20:19.528684', NULL, 4, 'edf0cbe5-be25-4593-bd31-5aa276075005', 'OPEN', '2026-12-27 10:20:19.529188', 1, 'admin@yogadaily.vn', 'Quản trị viên Hệ thống', NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (9, 'GUEST', 'CUSTOMER', 'WEB_WIDGET', '2026-12-27 10:27:45.939888', '2026-12-27 10:27:47.816088', NULL, 2, 'e8cea3d8-35b2-4056-bcbe-2620c52fe2ec', 'OPEN', '2026-12-27 10:27:47.826922', NULL, NULL, NULL, NULL, false, NULL);
INSERT INTO public.chat_sessions VALUES (11, 'GUEST', 'CUSTOMER', 'MESSENGER', '2026-12-27 10:31:42.766757', '2026-12-27 10:31:43.958533', NULL, 2, 'e8ae03b9-f21a-410c-b050-5c0995c08d30', 'OPEN', '2026-12-27 10:31:43.959046', NULL, 'fb-customer-001', 'Thành Phúc', 'fb-customer-001', false, NULL);
INSERT INTO public.chat_sessions VALUES (10, 'ADMIN', 'ADMIN', 'ADMIN_COPILOT', '2026-12-27 10:30:49.417696', '2026-12-27 10:31:57.544914', NULL, 4, 'bb8658c4-0bd7-4fc1-b8ea-b5ca435a4157', 'OPEN', '2026-12-27 10:31:57.544914', 1, 'admin@yogadaily.vn', 'Quản trị viên Hệ thống', NULL, false, NULL);


--
-- Data for Name: chatbot_faqs; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.chatbot_faqs VALUES (1, 'Mở trang Kích hoạt mã', 'student.html#activate', true, 'Để kích hoạt mã khóa học Online:
1. Đăng nhập tài khoản học viên.
2. Vào mục **Học viên → Kích hoạt mã khóa học** (`student.html#activate`).
3. Nhập mã kích hoạt được cấp và bấm xác nhận — khóa học sẽ mở khóa ngay lập tức!', 'COURSES', '2026-12-27 08:11:19.550892', 'kich hoat,ma kich hoat,activation code,nhap ma', 1, 'Cách kích hoạt mã khóa học Online như thế nào?', '2026-12-27 08:11:19.550892');
INSERT INTO public.chatbot_faqs VALUES (2, 'Xem Khóa học Online', 'courses.html', true, 'ZenflowYOGA hỗ trợ 2 hình thức thanh toán linh hoạt:
- **Thanh toán Online trực tuyến**: xác nhận tự động và mở khóa học ngay tức thì.
- **Chuyển khoản ngân hàng**: nộp chứng từ/ảnh biên lai tại trang Học viên để Kế toán đối soát và kích hoạt khóa học.', 'PAYMENT', '2026-12-27 08:11:19.554546', 'thanh toan,chuyen khoan,vnpay,cong thanh toan,chung tu', 2, 'ZenflowYOGA hỗ trợ những hình thức thanh toán nào?', '2026-12-27 08:11:19.555553');
INSERT INTO public.chatbot_faqs VALUES (3, 'Xem các lớp trực tiếp', 'classes.html', true, 'Với người mới hoàn toàn, bạn nên bắt đầu với **Yoga Cơ bản (Hatha / Nền tảng)** để làm quen kỹ thuật hít thở và định tuyến an toàn, hoặc thử ngay **Khóa Yoga Miễn phí 7 ngày** trước khi đăng ký lớp chính thức.', 'CLASSES', '2026-12-27 08:11:19.556733', 'chua tung tap,bat dau,moi tap,nen chon lop nao', 3, 'Người mới chưa từng tập Yoga nên chọn lớp nào?', '2026-12-27 08:11:19.557236');
INSERT INTO public.chatbot_faqs VALUES (4, 'Liên hệ trung tâm', 'about.html#contact', true, 'ZenflowYOGA hỗ trợ học viên đổi khung giờ linh hoạt và giải quyết các yêu cầu hoàn/hủy theo quy định minh bạch của trung tâm. Bạn có thể liên hệ Hotline hoặc để lại thông tin ngay trong khung chat để Tư vấn viên hỗ trợ cụ thể cho đơn hàng của bạn.', 'POLICY', '2026-12-27 08:11:19.559135', 'bao luu,doi lich,hoan tien,chinh sach,huy khoa', 4, 'Chính sách bảo lưu, đổi lịch hoặc hỗ trợ học viên ra sao?', '2026-12-27 08:11:19.559135');
INSERT INTO public.chatbot_faqs VALUES (5, 'Xem lịch tập tuần này', 'classes.html', true, 'Trung tâm đã trang bị sẵn thảm tập tiêu chuẩn, gạch Yoga, dây tập và khu vực nước uống. Bạn chỉ cần mặc trang phục co giãn thoải mái, mang khăn cá nhân và đến trước giờ tập khoảng 10 phút nhé!', 'GENERAL', '2026-12-27 08:11:19.561311', 'chuan bi,tham tap,quan ao,trang phuc,mang theo gi', 5, 'Cần chuẩn bị gì khi đi tập Yoga tại phòng tập?', '2026-12-27 08:11:19.561311');
INSERT INTO public.chatbot_faqs VALUES (6, 'Khám phá Khóa Online', 'courses.html', true, 'Tùy từng khóa học Online sẽ có quyền truy cập **Trọn đời (LIFETIME)** hoặc theo số ngày cố định hiển thị rõ trên thẻ thông tin khóa học. Hệ thống tự động lưu tiến độ từng bài học để bạn dễ dàng học tiếp trên mọi thiết bị.', 'COURSES', '2026-12-27 08:11:19.562424', 'thoi han,xem lai,tron doi,bao lau,video', 6, 'Khóa học Yoga Online có giới hạn thời gian xem video không?', '2026-12-27 08:11:19.562424');
INSERT INTO public.chatbot_faqs VALUES (7, 'Mở Facebook chính thức ↗', 'https://www.facebook.com/thanh.phuc.930603', true, 'Bạn có thể truy cập và nhắn tin trực tiếp qua Facebook chính thức tại: https://www.facebook.com/thanh.phuc.930603', 'GENERAL', '2026-12-27 10:23:51.474878', 'facebook,fb,fanpage,trang facebook,link facebook,page', 7, 'Trang Facebook chính thức của ZenflowYOGA là gì?', '2026-12-27 10:23:51.474878');


--
-- Data for Name: class_registrations; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.class_registrations VALUES (1, 2, 2, 9, 'CLS-ORD-20261227-01B66D', 1200000.00, 0.00, 1200000.00, NULL, 'CASH', 'CANCELLED', 'CLS-TX-1058C77C-F', NULL, NULL, 'CANCELLED', '2026-12-27 09:58:39.91215', 'MESSENGER', 7, 1, NULL, 'Kiểm thử hoàn tất - hoàn lại chỗ trống');


--
-- Data for Name: class_schedules; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.class_schedules VALUES (3, 3, 1, '2027-01-01', '08:30:00', '11:30:00', 'Cơ sở Quận 3 - Hội trường Lớn', 'HYBRID', 25, 0, 'OPEN', 'Lịch khai giảng khóa mới', 0, '2026-12-27 08:11:19.406741');
INSERT INTO public.class_schedules VALUES (4, 1, 3, '2026-12-25', '17:30:00', '18:30:00', 'Cơ sở Quận 1 - Phòng Sen', 'OFFLINE', 20, 0, 'EXPIRED', 'Buổi đã diễn ra', 0, '2026-12-27 08:11:19.409741');
INSERT INTO public.class_schedules VALUES (1, 1, 1, '2026-12-28', '07:00:00', '08:00:00', 'Cơ sở Quận 1 - Phòng Sen', 'OFFLINE', 20, 0, 'OPEN', 'Khai giảng tuần này', 2, '2026-12-27 08:11:19.398636');
INSERT INTO public.class_schedules VALUES (2, 2, 2, '2026-12-29', '18:00:00', '19:15:00', 'Cơ sở Quận 1 - Phòng Bình An', 'OFFLINE', 15, 0, 'OPEN', 'Sẵn sàng nhận đăng ký', 2, '2026-12-27 08:11:19.404664');


--
-- Data for Name: course_enrollments; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.course_enrollments VALUES (1, 7, 1, NULL, NULL, 'ADMIN_GRANT', 'ACTIVE', '2026-12-27 08:11:19.510714', NULL, NULL, 0, NULL, 0);


--
-- Data for Name: course_lessons; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.course_lessons VALUES (1, 1, 1, 'Bài 1: Giới thiệu lộ trình & tư thế ngồi đúng', 'Hướng dẫn chuẩn bị thảm và hơi thở bụng.', 'https://stream.yogadaily.vn/private/basic/lesson1.m3u8', 600, 1, true, 'PUBLISHED', 0, '2026-12-27 08:11:19.472167');
INSERT INTO public.course_lessons VALUES (2, 1, 1, 'Bài 2: Chuỗi Chào Mặt Trời cơ bản', 'Thực hành chậm rãi 12 nhịp Chào Mặt Trời.', 'https://stream.yogadaily.vn/private/basic/lesson2.m3u8', 900, 2, false, 'PUBLISHED', 0, '2026-12-27 08:11:19.476176');
INSERT INTO public.course_lessons VALUES (3, 2, 1, 'Bài 3: Tư thế Chiến Binh & Thăng bằng', 'Tăng sức mạnh chân và độ tập trung.', 'https://stream.yogadaily.vn/private/basic/lesson3.m3u8', 1200, 1, false, 'PUBLISHED', 0, '2026-12-27 08:11:19.478763');
INSERT INTO public.course_lessons VALUES (4, 2, 1, 'Bài 4: Video đang bảo trì kỹ thuật', 'Bài kiểm tra trạng thái video tạm thời không khả dụng.', NULL, 600, 2, false, 'UNAVAILABLE', 0, '2026-12-27 08:11:19.479266');
INSERT INTO public.course_lessons VALUES (5, 3, 2, 'Bài 1: Khởi động khớp vai an toàn', 'Giải phóng áp lực vùng cổ cho người ngồi máy tính.', 'https://stream.yogadaily.vn/private/therapy/lesson1.m3u8', 780, 1, false, 'PUBLISHED', 0, '2026-12-27 08:11:19.481779');
INSERT INTO public.course_lessons VALUES (6, 3, 2, 'Bài 2: Kéo giãn cột sống ngực & lưng trên', 'Bài tập 20 phút buổi tối.', 'https://stream.yogadaily.vn/private/therapy/lesson2.m3u8', 1100, 2, false, 'PUBLISHED', 0, '2026-12-27 08:11:19.483283');


--
-- Data for Name: course_modules; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.course_modules VALUES (1, 1, 'Chương 1: Khởi động & Kỹ thuật Hít thở', 1, 0, '2026-12-27 08:11:19.468658');
INSERT INTO public.course_modules VALUES (2, 1, 'Chương 2: Các tư thế nền tảng', 2, 0, '2026-12-27 08:11:19.47668');
INSERT INTO public.course_modules VALUES (3, 2, 'Chương 1: Giải tỏa Cổ Vai Gáy', 1, 0, '2026-12-27 08:11:19.480775');


--
-- Data for Name: course_reviews; Type: TABLE DATA; Schema: public; Owner: postgres
--



--
-- Data for Name: email_logs; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.email_logs VALUES (1, 'hv.0909888777@zenflow.vn', '[ZenflowYOGA] Thông báo đăng ký lớp Yoga Cơ bản cho Người mới', 'Xin chào Nguyễn Thảo Vy,

Nhân viên ZenflowYOGA đã hoàn tất giữ chỗ lớp Yoga Cơ bản cho Người mới cho bạn.
- Kênh tiếp nhận: MESSENGER
- Lịch học: 2026-12-28 (07:00 - 08:00)
- Địa điểm: Cơ sở Quận 1 - Phòng Sen
- Mã đăng ký: CLS-ORD-20261227-01B66D
- Trạng thái thanh toán: PENDING_VERIFICATION', 'CLASS_REGISTERED', 'LOGGED', NULL, '2026-12-27 09:58:39.967964');
INSERT INTO public.email_logs VALUES (2, 'hv.0909888777@zenflow.vn', '[ZenflowYOGA] Thông báo đổi lịch lớp Yoga Trị liệu Cột sống & Vai Gáy', 'Xin chào Nguyễn Thảo Vy,

Lịch học của bạn đã được chuyển thành công:
- Lịch cũ: Yoga Cơ bản cho Người mới (2026-12-28 07:00)
- Lịch mới: Yoga Trị liệu Cột sống & Vai Gáy (2026-12-29 18:00 - 19:15)
- Địa điểm: Cơ sở Quận 1 - Phòng Bình An
- Ghi chú: Khách muốn tập buổi tối', 'CLASS_SWITCHED', 'LOGGED', NULL, '2026-12-27 09:59:20.167966');
INSERT INTO public.email_logs VALUES (3, 'hv.0909888777@zenflow.vn', '[ZenflowYOGA] Thông báo hủy lịch lớp Yoga Trị liệu Cột sống & Vai Gáy', 'Xin chào Nguyễn Thảo Vy,

Đăng ký lớp Yoga Trị liệu Cột sống & Vai Gáy ngày 2026-12-29 đã được hủy theo yêu cầu.
- Lý do: Kiểm thử hoàn tất - hoàn lại chỗ trống', 'CLASS_CANCELLED', 'LOGGED', NULL, '2026-12-27 09:59:38.58099');


--
-- Data for Name: instructors; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.instructors VALUES (1, NULL, 'Nguyễn Minh Anh', 'Giám đốc Chuyên môn', 'MASTER', 'Yoga Cơ bản & Đào tạo HLV 200h', 10, 'Chứng chỉ Yoga Alliance E-RYT 500, hơn 10 năm đào tạo HLV Yoga.', NULL, true, 0, '2026-12-27 08:11:19.3725');
INSERT INTO public.instructors VALUES (2, NULL, 'Phạm Thu Hà', 'Giảng viên Trị liệu', 'SENIOR_TRAINER', 'Yoga Trị liệu Cổ Vai Gáy & Phục hồi', 7, 'Chuyên sâu Yoga phục hồi cột sống cho dân văn phòng.', NULL, true, 0, '2026-12-27 08:11:19.376159');
INSERT INTO public.instructors VALUES (3, NULL, 'Võ Quốc Bảo', 'HLV Vinyasa & Giảm cân', 'CERTIFIED_INSTRUCTOR', 'Vinyasa Flow & Yoga Giảm cân', 5, 'Thiết kế giáo trình đốt mỡ an toàn, tăng sức bền.', NULL, true, 0, '2026-12-27 08:11:19.377957');


--
-- Data for Name: leads; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.leads VALUES (1, 'CONSULTATION', 'Nguyễn Thảo Vy', 'thaovy@example.com', '0912345678', 'Yoga Trị liệu Cổ Vai Gáy', NULL, 'WEBSITE_CONSULTATION', true, 'NEW', 'NOT_APPLICABLE', NULL, NULL, '2026-12-27 08:11:19.436568', '2026-12-27 08:11:19.436568');
INSERT INTO public.leads VALUES (2, 'FREE_7_DAYS', 'Đỗ Minh Quân', 'minhquan@example.com', '0988777666', 'Chương trình 7 ngày trẻ, khỏe, đẹp cùng Yoga', NULL, 'FREE_7_DAYS_LANDING', true, 'CONTACTED', 'SENT', NULL, NULL, '2026-12-27 08:11:19.440258', '2026-12-27 08:11:19.440258');
INSERT INTO public.leads VALUES (3, 'CONTACT', 'Phạm Quỳnh Anh', 'quynhanh@example.com', '0903112233', 'Hỏi về lớp Yoga Doanh nghiệp', 'Công ty mình có 25 nhân sự muốn tổ chức lớp Yoga chiều thứ 6 hàng tuần.', 'CONTACT_PAGE', true, 'NEW', 'NOT_APPLICABLE', NULL, NULL, '2026-12-27 08:11:19.442535', '2026-12-27 08:11:19.442535');


--
-- Data for Name: lesson_progress; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.lesson_progress VALUES (1, 1, 7, 1, 10, false, '2026-12-27 08:13:41.408286');
INSERT INTO public.lesson_progress VALUES (2, 1, 7, 2, 10, false, '2026-12-27 08:13:48.126277');


--
-- Data for Name: notifications; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.notifications VALUES (1, 9, 'CLASS_REGISTERED', 'Đã giữ chỗ lớp học thành công', 'Nhân viên ZenflowYOGA đã đăng ký lớp ''Yoga Cơ bản cho Người mới'' ngày 2026-12-28 (07:00) cho bạn.', false, '2026-12-27 09:58:39.956624');
INSERT INTO public.notifications VALUES (2, 9, 'CLASS_SWITCHED', 'Đổi lịch học thành công', 'Lịch học của bạn đã được chuyển sang ''Yoga Trị liệu Cột sống & Vai Gáy'' ngày 2026-12-29 lúc 18:00.', false, '2026-12-27 09:59:20.161909');
INSERT INTO public.notifications VALUES (3, 9, 'CLASS_CANCELLED', 'Thông báo hủy đăng ký lớp', 'Đăng ký lớp ''Yoga Trị liệu Cột sống & Vai Gáy'' ngày 2026-12-29 đã được hủy. Lý do: Kiểm thử hoàn tất - hoàn lại chỗ trống', false, '2026-12-27 09:59:38.57643');


--
-- Data for Name: online_courses; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.online_courses VALUES (1, 'ONL-BASIC-01', 'yoga-co-ban-tai-nha-30-ngay', 'Yoga Cơ bản Tại nhà 30 Ngày', 'YOGA_CO_BAN', 1, 'Lộ trình 30 ngày làm quen hơi thở và 25 tư thế nền tảng cho người mới.', 'Lộ trình 30 ngày làm quen hơi thở và 25 tư thế nền tảng cho người mới. Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.', 'https://cdn.yogadaily.vn/thumbs/basic-30d.jpg', 'https://cdn.yogadaily.vn/intro/basic-30d.mp4', 990000.00, 690000.00, false, 'LIFETIME', NULL, 'PUBLISHED', 0, '2026-12-27 08:11:19.458271', '2026-12-27 08:11:19.458271');
INSERT INTO public.online_courses VALUES (2, 'ONL-THERAPY-01', 'yoga-tri-lieu-co-vai-gay', 'Yoga Trị liệu Cổ Vai Gáy & Thư giãn Cột sống', 'TRI_LIEU_PHUC_HOI', 2, 'Giảm đau mỏi vai gáy, cải thiện giấc ngủ chỉ với 20 phút mỗi tối.', 'Giảm đau mỏi vai gáy, cải thiện giấc ngủ chỉ với 20 phút mỗi tối. Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.', 'https://cdn.yogadaily.vn/thumbs/therapy.jpg', 'https://cdn.yogadaily.vn/intro/therapy.mp4', 1290000.00, 890000.00, false, 'LIFETIME', NULL, 'PUBLISHED', 0, '2026-12-27 08:11:19.462136', '2026-12-27 08:11:19.462136');
INSERT INTO public.online_courses VALUES (3, 'ONL-SLIM-01', 'yoga-giam-can-thon-gon-21-ngay', 'Yoga Giảm cân & Săn chắc 21 Ngày', 'GIAM_CAN', 3, 'Chuỗi bài Vinyasa đốt mỡ toàn thân, giữ vóc dáng linh hoạt.', 'Chuỗi bài Vinyasa đốt mỡ toàn thân, giữ vóc dáng linh hoạt. Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.', 'https://cdn.yogadaily.vn/thumbs/slim21.jpg', 'https://cdn.yogadaily.vn/intro/slim21.mp4', 1190000.00, NULL, false, 'FIXED_DAYS', 180, 'PUBLISHED', 0, '2026-12-27 08:11:19.463644', '2026-12-27 08:11:19.463644');
INSERT INTO public.online_courses VALUES (4, 'ONL-TTC-01', 'nen-tang-dao-tao-hlv-yoga-online', 'Nền tảng Đào tạo HLV Yoga Online', 'DAO_TAO_HLV', 1, 'Giải phẫu học ứng dụng và phương pháp đứng lớp cho HLV tương lai.', 'Giải phẫu học ứng dụng và phương pháp đứng lớp cho HLV tương lai. Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.', 'https://cdn.yogadaily.vn/thumbs/ttc-online.jpg', 'https://cdn.yogadaily.vn/intro/ttc.mp4', NULL, NULL, true, 'LIFETIME', NULL, 'PUBLISHED', 0, '2026-12-27 08:11:19.465147', '2026-12-27 08:11:19.465147');
INSERT INTO public.online_courses VALUES (5, 'ONL-OLD-01', 'yoga-tet-2025-ngung-ban', 'Yoga Đón Xuân (Ngừng bán)', 'YOGA_CO_BAN', 3, 'Khóa chuyên đề theo mùa hiện đã ngừng tuyển sinh.', 'Khóa chuyên đề theo mùa hiện đã ngừng tuyển sinh. Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.', 'https://cdn.yogadaily.vn/thumbs/old.jpg', NULL, 490000.00, NULL, false, 'LIFETIME', NULL, 'DISCONTINUED', 0, '2026-12-27 08:11:19.466151', '2026-12-27 08:11:19.466151');
INSERT INTO public.online_courses VALUES (6, 'ONL-DRAFT-01', 'khoa-hoc-nhap-chua-xuat-ban', 'Khóa học Đang biên tập (Nháp)', 'GIAM_CAN', 3, 'Bản nháp nội bộ, không hiển thị công khai.', 'Bản nháp nội bộ, không hiển thị công khai. Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.', NULL, NULL, 790000.00, NULL, false, 'LIFETIME', NULL, 'DRAFT', 0, '2026-12-27 08:11:19.467655', '2026-12-27 08:11:19.467655');


--
-- Data for Name: orders; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.orders VALUES (1, 'ORD-SEED-001', 7, 1, 'Yoga Cơ bản Tại nhà 30 Ngày', 990000.00, 690000.00, 0.00, 690000.00, NULL, 'ONLINE_GATEWAY', 'COMPLETED', NULL, '2026-12-27 08:11:19.536607', '2026-12-27 08:11:19.536607');
INSERT INTO public.orders VALUES (2, 'ORD-SEED-002', 8, 3, 'Yoga Giảm cân & Săn chắc 21 Ngày', 1190000.00, 1190000.00, 0.00, 1190000.00, NULL, 'BANK_TRANSFER', 'AWAITING_VERIFICATION', NULL, '2026-12-27 08:11:19.542714', '2026-12-27 08:11:19.542714');
INSERT INTO public.orders VALUES (3, 'ORD-SEED-003', 8, 1, 'Yoga Cơ bản Tại nhà 30 Ngày', 990000.00, 690000.00, 0.00, 690000.00, NULL, NULL, 'CANCELLED', 'Học viên đổi ý', '2026-12-27 08:11:19.544791', '2026-12-27 08:11:19.544791');


--
-- Data for Name: payments; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.payments VALUES (1, 1, 7, 690000.00, 'ONLINE_GATEWAY', 'PAID', 'TX-SEED-PAID-001', 'ORD-SEED-001', NULL, NULL, false, NULL, NULL, NULL, '2026-12-25 08:11:19.539076', '2026-12-27 08:11:19.539076');
INSERT INTO public.payments VALUES (2, 2, 8, 1190000.00, 'BANK_TRANSFER', 'PENDING_VERIFICATION', 'TX-SEED-BANK-002', 'ORD-SEED-002', 'Đã CK Vietcombank lúc 09:30 nội dung ORD-SEED-002', NULL, false, NULL, NULL, NULL, NULL, '2026-12-27 08:11:19.543742');


--
-- Data for Name: permissions; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.permissions VALUES (1, 'CONTENT_MANAGE', 'Quản lý nội dung website, blog, video công khai');
INSERT INTO public.permissions VALUES (2, 'COURSE_MANAGE', 'Quản lý lớp học, lịch tập, khóa học Online & bài giảng');
INSERT INTO public.permissions VALUES (3, 'LEAD_MANAGE', 'Quản lý Lead, tư vấn, liên hệ');
INSERT INTO public.permissions VALUES (4, 'PAYMENT_VERIFY', 'Xác nhận thanh toán thủ công, đối soát & hoàn tiền');
INSERT INTO public.permissions VALUES (5, 'USER_MANAGE', 'Quản lý tài khoản & phân quyền');
INSERT INTO public.permissions VALUES (6, 'REPORT_VIEW', 'Xem báo cáo thống kê vận hành');
INSERT INTO public.permissions VALUES (7, 'AUDIT_VIEW', 'Xem nhật ký thao tác hệ thống');


--
-- Data for Name: promotions; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.promotions VALUES (1, 'YOGA20', 'Ưu đãi Học viên mới giảm 20%', 'Giảm 20% cho đơn từ 500.000 VND.', 'PERCENT', 20.00, 500000.00, 200, 0, NULL, '2026-12-22', '2027-02-25', true, '2026-12-27 08:11:19.422713');
INSERT INTO public.promotions VALUES (2, 'SAVE100K', 'Voucher giảm trực tiếp 100.000 VND', 'Áp dụng cho đơn từ 800.000 VND.', 'FIXED', 100000.00, 800000.00, 50, 0, NULL, '2026-12-22', '2027-02-10', true, '2026-12-27 08:11:19.428237');


--
-- Data for Name: revoked_tokens; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.revoked_tokens VALUES (1, '11a8efc65c0f4623db94ff20f7040d6255683d87b8bc3e6f2f118441e3642856', '2026-12-28 08:12:28', '2026-12-27 08:14:12.273855');
INSERT INTO public.revoked_tokens VALUES (2, '2332ffb0b59de69381363d20f50d9734b7265296bce3250ad31285b9c31d5120', '2026-12-28 08:14:20', '2026-12-27 08:59:17.132779');
INSERT INTO public.revoked_tokens VALUES (3, '20d581191d7f07df6f9ec4046c1cee545efe6e2524b0b4b215b3ede56fbc682c', '2026-12-28 08:59:27', '2026-12-27 08:59:48.840389');
INSERT INTO public.revoked_tokens VALUES (4, '9104467bd93b8e8a0dc98533d1e58b3db630bd550cf2084aa072b1a3c4c92aa1', '2026-12-28 09:00:01', '2026-12-27 09:55:57.796966');
INSERT INTO public.revoked_tokens VALUES (5, '0214135164b2ce495500a8012cf39abd9177e69eb03e448bb61a9565f64fa7ec', '2026-12-28 10:15:48', '2026-12-27 10:16:03.64577');
INSERT INTO public.revoked_tokens VALUES (6, '641e6b27bc9d92ba67eeb808f5018a97f23b74b531a5e444adfa6843eb67290f', '2026-12-28 10:16:11', '2026-12-27 10:16:20.421255');
INSERT INTO public.revoked_tokens VALUES (7, 'c1afba439c7d6e4b6a8d92c628083ee03106c83c98370ea493972c264fd3b904', '2026-12-28 10:16:42', '2026-12-27 10:18:25.065541');


--
-- Data for Name: role_permissions; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.role_permissions VALUES (3, 6);
INSERT INTO public.role_permissions VALUES (3, 3);
INSERT INTO public.role_permissions VALUES (4, 1);
INSERT INTO public.role_permissions VALUES (5, 6);
INSERT INTO public.role_permissions VALUES (5, 2);
INSERT INTO public.role_permissions VALUES (6, 6);
INSERT INTO public.role_permissions VALUES (6, 4);
INSERT INTO public.role_permissions VALUES (7, 6);
INSERT INTO public.role_permissions VALUES (7, 4);
INSERT INTO public.role_permissions VALUES (7, 3);
INSERT INTO public.role_permissions VALUES (7, 1);
INSERT INTO public.role_permissions VALUES (7, 5);
INSERT INTO public.role_permissions VALUES (7, 7);
INSERT INTO public.role_permissions VALUES (7, 2);


--
-- Data for Name: roles; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.roles VALUES (1, 'STUDENT', 'Học viên', 'Đăng ký, mua khóa học, học bài và theo dõi tiến độ');
INSERT INTO public.roles VALUES (2, 'INSTRUCTOR', 'Huấn luyện viên / Giảng viên', 'Giảng dạy chuyên môn');
INSERT INTO public.roles VALUES (3, 'CONSULTANT', 'Nhân viên tư vấn', 'Tiếp nhận và chăm sóc Lead');
INSERT INTO public.roles VALUES (4, 'CONTENT_EDITOR', 'Nhân viên nội dung', 'Quản lý trang giới thiệu, blog, video công khai');
INSERT INTO public.roles VALUES (5, 'COURSE_MANAGER', 'Quản lý đào tạo', 'Quản lý khóa học, bài học, lịch tập, mã kích hoạt');
INSERT INTO public.roles VALUES (6, 'ACCOUNTANT', 'Nhân viên kế toán', 'Xác nhận thanh toán thủ công, đối soát & hoàn tiền');
INSERT INTO public.roles VALUES (7, 'ADMIN', 'Quản trị viên', 'Toàn quyền cấu hình, phân quyền & nhật ký hệ thống');


--
-- Data for Name: site_contents; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.site_contents VALUES (1, 'home-hero', 'HOME', 'Yoga Daily — Khỏe Thân, An Tâm, Sống Trọn Vẹn', 'Trung tâm Yoga trực tiếp & Nền tảng học Yoga Online chuẩn bài bản.', 'Chào mừng bạn đến với Yoga Daily. Khám phá lớp học trực tiếp, lịch khai giảng và khóa học video học mọi lúc mọi nơi.', 'https://cdn.yogadaily.vn/banners/home-hero.jpg', NULL, 'PUBLISHED', 1, 0, NULL, '2026-12-27 08:11:19.324852', '2026-12-27 08:11:19.324852');
INSERT INTO public.site_contents VALUES (2, 'about-brand', 'ABOUT', 'Giới thiệu Thương hiệu Yoga Daily', 'Hơn 10 năm đồng hành cùng sức khỏe cộng đồng Việt Nam.', 'Yoga Daily được sáng lập với sứ mệnh lan tỏa phương pháp tập luyện Yoga khoa học, an toàn cho mọi lứa tuổi.', 'https://cdn.yogadaily.vn/about/studio.jpg', NULL, 'PUBLISHED', 2, 0, NULL, '2026-12-27 08:11:19.336182', '2026-12-27 08:11:19.336182');
INSERT INTO public.site_contents VALUES (3, 'vision-mission', 'VISION_MISSION', 'Tầm nhìn, Sứ mệnh & Giá trị Cốt lõi', 'Sức khỏe bền vững bắt đầu từ hơi thở mỗi ngày.', 'Tầm nhìn: Trở thành hệ sinh thái Yoga chuẩn mực hàng đầu. Giá trị: Tận tâm – Khoa học – Cộng đồng.', NULL, NULL, 'PUBLISHED', 3, 0, NULL, '2026-12-27 08:11:19.338254', '2026-12-27 08:11:19.338254');
INSERT INTO public.site_contents VALUES (4, 'service-corporate', 'SERVICE', 'Dịch vụ Yoga Doanh nghiệp & Workshop', 'Thiết kế chương trình chăm sóc sức khỏe nhân sự tại văn phòng.', 'Cung cấp HLV chuyên nghiệp đến trực tiếp doanh nghiệp, workshop giảm stress cổ vai gáy và Yoga Retreat.', NULL, NULL, 'PUBLISHED', 4, 0, NULL, '2026-12-27 08:11:19.340759', '2026-12-27 08:11:19.340759');
INSERT INTO public.site_contents VALUES (5, 'recruitment-hlv', 'RECRUITMENT', 'Tuyển dụng Huấn luyện viên Yoga & Tư vấn viên', 'Gia nhập đội ngũ Yoga Daily năng động, chuyên nghiệp.', 'Tuyển dụng HLV Yoga có chứng chỉ 200h trở lên và Tư vấn viên tuyển sinh làm việc tại TP.HCM.', NULL, NULL, 'PUBLISHED', 5, 0, NULL, '2026-12-27 08:11:19.342281', '2026-12-27 08:11:19.342281');
INSERT INTO public.site_contents VALUES (6, 'contact-info', 'CONTACT_INFO', 'Thông tin Liên hệ Chính thức', 'Hotline, địa chỉ cơ sở và email hỗ trợ học viên.', 'Địa chỉ: 123 Nguyễn Đình Chiểu, Quận 3, TP.HCM | Hotline: 1900 6868 | Email: support@yogadaily.vn | Giờ làm việc: 06:00 - 21:00 hằng ngày.', NULL, '{"hotline":"1900 6868","email":"support@yogadaily.vn","address":"123 Nguyễn Đình Chiểu, Quận 3, TP.HCM"}', 'PUBLISHED', 6, 0, NULL, '2026-12-27 08:11:19.34479', '2026-12-27 08:11:19.34479');
INSERT INTO public.site_contents VALUES (7, 'draft-secret-promo', 'HOME', 'Trang Nháp Nội bộ (Chưa xuất bản)', 'Bản nháp kiểm tra quy tắc không lộ nội dung DRAFT.', 'Nội dung nháp này không bao giờ được hiển thị ở API công khai.', NULL, NULL, 'DRAFT', 99, 0, NULL, '2026-12-27 08:11:19.346344', '2026-12-27 08:11:19.346344');


--
-- Data for Name: social_channel_links; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.social_channel_links VALUES (1, 'DEFAULT', 'https://www.facebook.com/thanh.phuc.930603', 'https://zalo.me/02838996868', 'Facebook ZenflowYOGA', 'Zalo ZenflowYOGA', '2026-12-27 10:44:28.85884');


--
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.users VALUES (1, 'Quản trị viên Hệ thống', 'admin@yogadaily.vn', '$2a$10$L2KlrOcGYC9N0GzMXQfDFeHvxDOFuo/waPiGvr38TyxVXNMJtA8CK', '0901000001', NULL, 7, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:18.618392', '2026-12-27 08:11:18.618392');
INSERT INTO public.users VALUES (2, 'Kế toán Thanh toán', 'accountant@yogadaily.vn', '$2a$10$HJnf432WslTowvqfjp20QuiC9nK0S.CxGOiEPZxNbRaoSNcymAzTq', '0901000002', NULL, 6, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:18.712723', '2026-12-27 08:11:18.712723');
INSERT INTO public.users VALUES (3, 'Biên tập Nội dung', 'editor@yogadaily.vn', '$2a$10$PUYaoQcIV2MTxqcO2oQJtOAXQoR2RnhvI9/4FdVL6V00Edl/ltX2O', '0901000003', NULL, 4, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:18.786426', '2026-12-27 08:11:18.786426');
INSERT INTO public.users VALUES (4, 'Quản lý Đào tạo', 'coursemanager@yogadaily.vn', '$2a$10$GJZ1orJbBYvCe.HVzae8Fu.oHSHbcbfk2G418eZSpy8l.l8a4yVdC', '0901000004', NULL, 5, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:18.85588', '2026-12-27 08:11:18.85588');
INSERT INTO public.users VALUES (5, 'Tư vấn viên Tuyển sinh', 'consultant@yogadaily.vn', '$2a$10$M3VN.sZdJOHYerse/Gs38ulrE871Cy2E8/KjcnbXgPm3Pa5HlLDtG', '0901000005', NULL, 3, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:18.941431', '2026-12-27 08:11:18.941431');
INSERT INTO public.users VALUES (6, 'HLV Nguyễn Minh Anh', 'instructor@yogadaily.vn', '$2a$10$dVJuXeWq0f7ILOqF3AhkfePKqz//A56tnEj9ZL4duP4TCKofo5QP.', '0901000006', NULL, 2, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:19.013683', '2026-12-27 08:11:19.013683');
INSERT INTO public.users VALUES (7, 'Trần Ngọc Mai', 'student@yogadaily.vn', '$2a$10$19nMOs79xze8IlP/GfWYNeOUNwGdsLz23H0JI3WLSCtPu0ujobgaC', '0909111222', NULL, 1, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:19.091754', '2026-12-27 08:11:19.091754');
INSERT INTO public.users VALUES (8, 'Lê Hoàng Nam', 'student2@yogadaily.vn', '$2a$10$6RY8bj4DfIy92AdWWeRdYuAHByVPipq9FD5jmWdkxjuo.WLwS4SNC', '0909333444', NULL, 1, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 08:11:19.212298', '2026-12-27 08:11:19.212298');
INSERT INTO public.users VALUES (9, 'Nguyễn Thảo Vy', 'hv.0909888777@zenflow.vn', '$2a$10$3ANpO0rxXUCSTyVVuXFcn.DZ9tovX3p6CqSRDGWRj5Vv8K/mGQiH.', '0909888777', NULL, 1, 'ACTIVE', 0, NULL, NULL, NULL, '2026-12-27 09:58:39.821363', '2026-12-27 09:58:39.821363');


--
-- Data for Name: yoga_classes; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.yoga_classes VALUES (1, 'CLS-BASIC', 'Yoga Cơ bản cho Người mới', 'YOGA_CO_BAN', 'BEGINNER', 'Người mới bắt đầu, nhân viên văn phòng', 'OFFLINE', 60, 1200000.00, false, 'Xây dựng nền tảng hơi thở và tư thế an toàn.', 'Xây dựng nền tảng hơi thở và tư thế an toàn.', 1, 'PUBLISHED', 0, '2026-12-27 08:11:19.379347', '2026-12-27 08:11:19.379347');
INSERT INTO public.yoga_classes VALUES (2, 'CLS-THERAPY', 'Yoga Trị liệu Cột sống & Vai Gáy', 'TRI_LIEU', 'ALL_LEVELS', 'Người đau mỏi vai gáy, ngồi nhiều', 'OFFLINE', 75, 1800000.00, false, 'Kéo giãn giải tỏa căng cứng cột sống chuẩn y khoa.', 'Kéo giãn giải tỏa căng cứng cột sống chuẩn y khoa.', 2, 'PUBLISHED', 0, '2026-12-27 08:11:19.390871', '2026-12-27 08:11:19.390871');
INSERT INTO public.yoga_classes VALUES (3, 'CLS-TTC200', 'Đào tạo HLV Yoga Chuyên nghiệp 200h', 'DAO_TAO_HLV', 'ADVANCED', 'Học viên định hướng trở thành HLV chuyên nghiệp', 'HYBRID', 180, NULL, true, 'Chương trình cấp bằng quốc tế, vui lòng liên hệ để nhận học phí ưu đãi.', 'Chương trình cấp bằng quốc tế, vui lòng liên hệ để nhận học phí ưu đãi.', 1, 'PUBLISHED', 0, '2026-12-27 08:11:19.392621', '2026-12-27 08:11:19.392621');
INSERT INTO public.yoga_classes VALUES (4, 'CLS-CLOSED', 'Chuyên đề Yoga Bầu Khóa K12', 'CHUYEN_DE', 'ALL_LEVELS', 'Mẹ bầu tam cá nguyệt 2-3', 'OFFLINE', 60, 1500000.00, false, 'Khóa K12 đã đủ học viên và tạm ngừng nhận đăng ký.', 'Khóa K12 đã đủ học viên và tạm ngừng nhận đăng ký.', 2, 'CLOSED_ENROLLMENT', 0, '2026-12-27 08:11:19.39513', '2026-12-27 08:11:19.39513');
INSERT INTO public.yoga_classes VALUES (5, 'CLS-DRAFT', 'Lớp Nội bộ Đang soạn thảo', 'CHUYEN_DE', 'INTERMEDIATE', 'Bản nháp chưa công bố', 'OFFLINE', 60, 900000.00, false, 'Không được phép hiển thị ra API công khai.', 'Không được phép hiển thị ra API công khai.', 3, 'DRAFT', 0, '2026-12-27 08:11:19.396636', '2026-12-27 08:11:19.396636');


--
-- Name: activation_codes_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.activation_codes_id_seq', 2, true);


--
-- Name: audit_logs_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.audit_logs_id_seq', 3, true);


--
-- Name: blog_posts_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.blog_posts_id_seq', 3, true);


--
-- Name: cancellation_requests_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.cancellation_requests_id_seq', 1, false);


--
-- Name: channel_tokens_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.channel_tokens_id_seq', 1, false);


--
-- Name: chat_messages_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.chat_messages_id_seq', 32, true);


--
-- Name: chat_sessions_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.chat_sessions_id_seq', 11, true);


--
-- Name: chatbot_faqs_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.chatbot_faqs_id_seq', 7, true);


--
-- Name: class_registrations_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.class_registrations_id_seq', 1, true);


--
-- Name: class_schedules_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.class_schedules_id_seq', 4, true);


--
-- Name: course_enrollments_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.course_enrollments_id_seq', 1, true);


--
-- Name: course_lessons_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.course_lessons_id_seq', 6, true);


--
-- Name: course_modules_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.course_modules_id_seq', 3, true);


--
-- Name: course_reviews_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.course_reviews_id_seq', 1, false);


--
-- Name: email_logs_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.email_logs_id_seq', 3, true);


--
-- Name: instructors_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.instructors_id_seq', 3, true);


--
-- Name: leads_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.leads_id_seq', 3, true);


--
-- Name: lesson_progress_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_progress_id_seq', 2, true);


--
-- Name: notifications_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.notifications_id_seq', 3, true);


--
-- Name: online_courses_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.online_courses_id_seq', 6, true);


--
-- Name: orders_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.orders_id_seq', 3, true);


--
-- Name: payments_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.payments_id_seq', 2, true);


--
-- Name: permissions_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.permissions_id_seq', 7, true);


--
-- Name: promotions_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.promotions_id_seq', 2, true);


--
-- Name: revoked_tokens_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.revoked_tokens_id_seq', 7, true);


--
-- Name: roles_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.roles_id_seq', 7, true);


--
-- Name: site_contents_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.site_contents_id_seq', 7, true);


--
-- Name: social_channel_links_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.social_channel_links_id_seq', 1, true);


--
-- Name: users_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.users_id_seq', 9, true);


--
-- Name: yoga_classes_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.yoga_classes_id_seq', 5, true);


--
-- Name: activation_codes activation_codes_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_codes
    ADD CONSTRAINT activation_codes_code_key UNIQUE (code);


--
-- Name: activation_codes activation_codes_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_codes
    ADD CONSTRAINT activation_codes_pkey PRIMARY KEY (id);


--
-- Name: audit_logs audit_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);


--
-- Name: blog_posts blog_posts_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_pkey PRIMARY KEY (id);


--
-- Name: blog_posts blog_posts_slug_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_slug_key UNIQUE (slug);


--
-- Name: cancellation_requests cancellation_requests_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests
    ADD CONSTRAINT cancellation_requests_pkey PRIMARY KEY (id);


--
-- Name: channel_tokens channel_tokens_channel_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.channel_tokens
    ADD CONSTRAINT channel_tokens_channel_key UNIQUE (channel);


--
-- Name: channel_tokens channel_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.channel_tokens
    ADD CONSTRAINT channel_tokens_pkey PRIMARY KEY (id);


--
-- Name: chat_messages chat_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.chat_messages
    ADD CONSTRAINT chat_messages_pkey PRIMARY KEY (id);


--
-- Name: chat_sessions chat_sessions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.chat_sessions
    ADD CONSTRAINT chat_sessions_pkey PRIMARY KEY (id);


--
-- Name: chatbot_faqs chatbot_faqs_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.chatbot_faqs
    ADD CONSTRAINT chatbot_faqs_pkey PRIMARY KEY (id);


--
-- Name: class_registrations class_registrations_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations
    ADD CONSTRAINT class_registrations_pkey PRIMARY KEY (id);


--
-- Name: class_registrations class_registrations_schedule_id_user_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations
    ADD CONSTRAINT class_registrations_schedule_id_user_id_key UNIQUE (schedule_id, user_id);


--
-- Name: class_schedules class_schedules_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_schedules
    ADD CONSTRAINT class_schedules_pkey PRIMARY KEY (id);


--
-- Name: course_enrollments course_enrollments_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT course_enrollments_pkey PRIMARY KEY (id);


--
-- Name: course_enrollments course_enrollments_user_id_course_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT course_enrollments_user_id_course_id_key UNIQUE (user_id, course_id);


--
-- Name: course_lessons course_lessons_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_lessons
    ADD CONSTRAINT course_lessons_pkey PRIMARY KEY (id);


--
-- Name: course_modules course_modules_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_modules
    ADD CONSTRAINT course_modules_pkey PRIMARY KEY (id);


--
-- Name: course_reviews course_reviews_course_id_user_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_reviews
    ADD CONSTRAINT course_reviews_course_id_user_id_key UNIQUE (course_id, user_id);


--
-- Name: course_reviews course_reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_reviews
    ADD CONSTRAINT course_reviews_pkey PRIMARY KEY (id);


--
-- Name: email_logs email_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.email_logs
    ADD CONSTRAINT email_logs_pkey PRIMARY KEY (id);


--
-- Name: instructors instructors_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.instructors
    ADD CONSTRAINT instructors_pkey PRIMARY KEY (id);


--
-- Name: leads leads_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.leads
    ADD CONSTRAINT leads_pkey PRIMARY KEY (id);


--
-- Name: lesson_progress lesson_progress_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress
    ADD CONSTRAINT lesson_progress_pkey PRIMARY KEY (id);


--
-- Name: lesson_progress lesson_progress_user_id_lesson_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress
    ADD CONSTRAINT lesson_progress_user_id_lesson_id_key UNIQUE (user_id, lesson_id);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: online_courses online_courses_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.online_courses
    ADD CONSTRAINT online_courses_code_key UNIQUE (code);


--
-- Name: online_courses online_courses_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.online_courses
    ADD CONSTRAINT online_courses_pkey PRIMARY KEY (id);


--
-- Name: online_courses online_courses_slug_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.online_courses
    ADD CONSTRAINT online_courses_slug_key UNIQUE (slug);


--
-- Name: orders orders_order_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_order_code_key UNIQUE (order_code);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: payments payments_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_pkey PRIMARY KEY (id);


--
-- Name: payments payments_transaction_ref_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_transaction_ref_key UNIQUE (transaction_ref);


--
-- Name: permissions permissions_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.permissions
    ADD CONSTRAINT permissions_code_key UNIQUE (code);


--
-- Name: permissions permissions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.permissions
    ADD CONSTRAINT permissions_pkey PRIMARY KEY (id);


--
-- Name: promotions promotions_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.promotions
    ADD CONSTRAINT promotions_code_key UNIQUE (code);


--
-- Name: promotions promotions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.promotions
    ADD CONSTRAINT promotions_pkey PRIMARY KEY (id);


--
-- Name: revoked_tokens revoked_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.revoked_tokens
    ADD CONSTRAINT revoked_tokens_pkey PRIMARY KEY (id);


--
-- Name: revoked_tokens revoked_tokens_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.revoked_tokens
    ADD CONSTRAINT revoked_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: role_permissions role_permissions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.role_permissions
    ADD CONSTRAINT role_permissions_pkey PRIMARY KEY (role_id, permission_id);


--
-- Name: roles roles_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_code_key UNIQUE (code);


--
-- Name: roles roles_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_pkey PRIMARY KEY (id);


--
-- Name: site_contents site_contents_page_key_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.site_contents
    ADD CONSTRAINT site_contents_page_key_key UNIQUE (page_key);


--
-- Name: site_contents site_contents_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.site_contents
    ADD CONSTRAINT site_contents_pkey PRIMARY KEY (id);


--
-- Name: social_channel_links social_channel_links_config_key_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.social_channel_links
    ADD CONSTRAINT social_channel_links_config_key_key UNIQUE (config_key);


--
-- Name: social_channel_links social_channel_links_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.social_channel_links
    ADD CONSTRAINT social_channel_links_pkey PRIMARY KEY (id);


--
-- Name: course_enrollments uk2ikyy9u68ld3vnvq089m4j1xg; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT uk2ikyy9u68ld3vnvq089m4j1xg UNIQUE (user_id, course_id);


--
-- Name: lesson_progress uk7lok1iwll7jsobapv1rmr563; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress
    ADD CONSTRAINT uk7lok1iwll7jsobapv1rmr563 UNIQUE (user_id, lesson_id);


--
-- Name: course_reviews ukclkpkumtu8netk6ldp6od66ws; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_reviews
    ADD CONSTRAINT ukclkpkumtu8netk6ldp6od66ws UNIQUE (course_id, user_id);


--
-- Name: class_registrations ukk7n3u5whbyukk7v8cqt7twhdg; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations
    ADD CONSTRAINT ukk7n3u5whbyukk7v8cqt7twhdg UNIQUE (schedule_id, user_id);


--
-- Name: chat_sessions ukt703kyd2aii73xrxjn5ex6dcv; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.chat_sessions
    ADD CONSTRAINT ukt703kyd2aii73xrxjn5ex6dcv UNIQUE (session_token);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: yoga_classes yoga_classes_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.yoga_classes
    ADD CONSTRAINT yoga_classes_code_key UNIQUE (code);


--
-- Name: yoga_classes yoga_classes_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.yoga_classes
    ADD CONSTRAINT yoga_classes_pkey PRIMARY KEY (id);


--
-- Name: idx_audit_logs_created; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_audit_logs_created ON public.audit_logs USING btree (created_at DESC);


--
-- Name: idx_audit_logs_entity; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_audit_logs_entity ON public.audit_logs USING btree (entity_type, entity_id);


--
-- Name: idx_blog_posts_status_cat; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_blog_posts_status_cat ON public.blog_posts USING btree (status, category);


--
-- Name: idx_chat_sessions_channel_ext; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_chat_sessions_channel_ext ON public.chat_sessions USING btree (channel, external_user_id);


--
-- Name: idx_class_registrations_channel_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_class_registrations_channel_status ON public.class_registrations USING btree (source_channel, status);


--
-- Name: idx_enrollments_user_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_enrollments_user_status ON public.course_enrollments USING btree (user_id, status);


--
-- Name: idx_leads_email_phone; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_leads_email_phone ON public.leads USING btree (email, phone);


--
-- Name: idx_leads_type_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_leads_type_status ON public.leads USING btree (lead_type, status, created_at DESC);


--
-- Name: idx_lesson_progress_user; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_lesson_progress_user ON public.lesson_progress USING btree (user_id, lesson_id);


--
-- Name: idx_lessons_course_order; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_lessons_course_order ON public.course_lessons USING btree (course_id, sort_order);


--
-- Name: idx_online_courses_status_cat; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_online_courses_status_cat ON public.online_courses USING btree (status, category);


--
-- Name: idx_orders_user_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_orders_user_status ON public.orders USING btree (user_id, status);


--
-- Name: idx_payments_order_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_payments_order_status ON public.payments USING btree (order_id, status);


--
-- Name: idx_schedules_date_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_schedules_date_status ON public.class_schedules USING btree (schedule_date, status);


--
-- Name: idx_site_contents_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_site_contents_status ON public.site_contents USING btree (status, section_type);


--
-- Name: idx_users_role; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_users_role ON public.users USING btree (role_id);


--
-- Name: idx_yoga_classes_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_yoga_classes_status ON public.yoga_classes USING btree (publish_status, category);


--
-- Name: activation_codes activation_codes_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_codes
    ADD CONSTRAINT activation_codes_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id) ON DELETE CASCADE;


--
-- Name: activation_codes activation_codes_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_codes
    ADD CONSTRAINT activation_codes_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: audit_logs audit_logs_actor_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_actor_id_fkey FOREIGN KEY (actor_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: blog_posts blog_posts_updated_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.blog_posts
    ADD CONSTRAINT blog_posts_updated_by_fkey FOREIGN KEY (updated_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: cancellation_requests cancellation_requests_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests
    ADD CONSTRAINT cancellation_requests_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id) ON DELETE CASCADE;


--
-- Name: cancellation_requests cancellation_requests_enrollment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests
    ADD CONSTRAINT cancellation_requests_enrollment_id_fkey FOREIGN KEY (enrollment_id) REFERENCES public.course_enrollments(id) ON DELETE CASCADE;


--
-- Name: cancellation_requests cancellation_requests_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests
    ADD CONSTRAINT cancellation_requests_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE SET NULL;


--
-- Name: cancellation_requests cancellation_requests_reviewed_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests
    ADD CONSTRAINT cancellation_requests_reviewed_by_fkey FOREIGN KEY (reviewed_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: cancellation_requests cancellation_requests_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cancellation_requests
    ADD CONSTRAINT cancellation_requests_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: class_registrations class_registrations_class_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations
    ADD CONSTRAINT class_registrations_class_id_fkey FOREIGN KEY (class_id) REFERENCES public.yoga_classes(id) ON DELETE CASCADE;


--
-- Name: class_registrations class_registrations_schedule_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations
    ADD CONSTRAINT class_registrations_schedule_id_fkey FOREIGN KEY (schedule_id) REFERENCES public.class_schedules(id) ON DELETE CASCADE;


--
-- Name: class_registrations class_registrations_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_registrations
    ADD CONSTRAINT class_registrations_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: class_schedules class_schedules_class_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_schedules
    ADD CONSTRAINT class_schedules_class_id_fkey FOREIGN KEY (class_id) REFERENCES public.yoga_classes(id) ON DELETE CASCADE;


--
-- Name: class_schedules class_schedules_instructor_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.class_schedules
    ADD CONSTRAINT class_schedules_instructor_id_fkey FOREIGN KEY (instructor_id) REFERENCES public.instructors(id) ON DELETE SET NULL;


--
-- Name: course_enrollments course_enrollments_activation_code_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT course_enrollments_activation_code_id_fkey FOREIGN KEY (activation_code_id) REFERENCES public.activation_codes(id) ON DELETE SET NULL;


--
-- Name: course_enrollments course_enrollments_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT course_enrollments_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id) ON DELETE CASCADE;


--
-- Name: course_enrollments course_enrollments_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT course_enrollments_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE SET NULL;


--
-- Name: course_enrollments course_enrollments_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_enrollments
    ADD CONSTRAINT course_enrollments_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: course_lessons course_lessons_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_lessons
    ADD CONSTRAINT course_lessons_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id) ON DELETE CASCADE;


--
-- Name: course_lessons course_lessons_module_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_lessons
    ADD CONSTRAINT course_lessons_module_id_fkey FOREIGN KEY (module_id) REFERENCES public.course_modules(id) ON DELETE CASCADE;


--
-- Name: course_modules course_modules_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_modules
    ADD CONSTRAINT course_modules_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id) ON DELETE CASCADE;


--
-- Name: course_reviews course_reviews_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_reviews
    ADD CONSTRAINT course_reviews_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id) ON DELETE CASCADE;


--
-- Name: course_reviews course_reviews_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.course_reviews
    ADD CONSTRAINT course_reviews_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: instructors instructors_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.instructors
    ADD CONSTRAINT instructors_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: leads leads_assigned_to_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.leads
    ADD CONSTRAINT leads_assigned_to_fkey FOREIGN KEY (assigned_to) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: lesson_progress lesson_progress_enrollment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress
    ADD CONSTRAINT lesson_progress_enrollment_id_fkey FOREIGN KEY (enrollment_id) REFERENCES public.course_enrollments(id) ON DELETE CASCADE;


--
-- Name: lesson_progress lesson_progress_lesson_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress
    ADD CONSTRAINT lesson_progress_lesson_id_fkey FOREIGN KEY (lesson_id) REFERENCES public.course_lessons(id) ON DELETE CASCADE;


--
-- Name: lesson_progress lesson_progress_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_progress
    ADD CONSTRAINT lesson_progress_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: notifications notifications_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: online_courses online_courses_instructor_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.online_courses
    ADD CONSTRAINT online_courses_instructor_id_fkey FOREIGN KEY (instructor_id) REFERENCES public.instructors(id) ON DELETE SET NULL;


--
-- Name: orders orders_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_course_id_fkey FOREIGN KEY (course_id) REFERENCES public.online_courses(id);


--
-- Name: orders orders_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: payments payments_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;


--
-- Name: payments payments_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: payments payments_verified_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_verified_by_fkey FOREIGN KEY (verified_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: promotions promotions_applicable_course_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.promotions
    ADD CONSTRAINT promotions_applicable_course_id_fkey FOREIGN KEY (applicable_course_id) REFERENCES public.online_courses(id) ON DELETE SET NULL;


--
-- Name: role_permissions role_permissions_permission_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.role_permissions
    ADD CONSTRAINT role_permissions_permission_id_fkey FOREIGN KEY (permission_id) REFERENCES public.permissions(id) ON DELETE CASCADE;


--
-- Name: role_permissions role_permissions_role_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.role_permissions
    ADD CONSTRAINT role_permissions_role_id_fkey FOREIGN KEY (role_id) REFERENCES public.roles(id) ON DELETE CASCADE;


--
-- Name: site_contents site_contents_updated_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.site_contents
    ADD CONSTRAINT site_contents_updated_by_fkey FOREIGN KEY (updated_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: users users_role_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_role_id_fkey FOREIGN KEY (role_id) REFERENCES public.roles(id);


--
-- Name: yoga_classes yoga_classes_instructor_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.yoga_classes
    ADD CONSTRAINT yoga_classes_instructor_id_fkey FOREIGN KEY (instructor_id) REFERENCES public.instructors(id) ON DELETE SET NULL;


--
-- PostgreSQL database dump complete
--

\unrestrict vA9Z4kZKzw3pk2KTCDd8wFex01OF9vBtDXGyowBMqRRcQQPXH6ldbkdilKuc9KL

