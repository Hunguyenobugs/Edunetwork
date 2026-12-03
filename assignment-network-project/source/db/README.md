# TAI LIEU THIET KE CO SO DU LIEU VA HUONG DAN CAU HINH SUPABASE

Thu muc: source/db/

## 1. TONG QUAN KIEN TRUC DU LIEU

He thong su dung PostgreSQL 15+ lam he quan tri co so du lieu quan he. 
O moi truong Production, co so du lieu duoc luu tru tren Supabase PostgreSQL thong qua che do Session Pooler (Shared Pooler, cong 5432).
O moi truong Development, he thong su dung PostgreSQL 15 container chay cuc bo qua Docker Compose.

Toan bo cau truc bang, quan he, chi muc (indexes) va du lieu khoi tao duoc quan ly thong nhat bang Flyway Migration dat tai:
`source/server/src/main/resources/db/migration/`

## 2. SO DO THUC THE QUAN HE (ERD - MERMAID)

```mermaid
erDiagram
    USERS ||--o{ PASSWORD_RESET_TOKENS : owns
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ CLASSES : creates
    USERS ||--o{ CLASS_MEMBERS : joins
    CLASSES ||--o{ CLASS_MEMBERS : contains
    CLASSES ||--o{ CONVERSATIONS : belongs_to
    USERS ||--o{ CONVERSATIONS : participant_a
    USERS ||--o{ CONVERSATIONS : participant_b
    CONVERSATIONS ||--o{ MESSAGES : contains
    USERS ||--o{ MESSAGES : sends
    MESSAGES ||--o{ MESSAGE_ATTACHMENTS : has
    STORED_FILES ||--o{ MESSAGE_ATTACHMENTS : referenced_by
    CLASSES ||--o{ ASSIGNMENTS : assigns
    USERS ||--o{ ASSIGNMENTS : created_by
    ASSIGNMENTS ||--o{ ASSIGNMENT_SUBMISSIONS : receives
    USERS ||--o{ ASSIGNMENT_SUBMISSIONS : submits
    STORED_FILES ||--o{ ASSIGNMENT_SUBMISSIONS : file
    ASSIGNMENT_SUBMISSIONS ||--o{ GRADE_HISTORY : logs
    USERS ||--o{ GRADE_HISTORY : graded_by
    CLASSES ||--o{ EXAMS : contains
    USERS ||--o{ EXAMS : creates
    EXAMS ||--o{ EXAM_QUESTIONS : contains
    EXAM_QUESTIONS ||--o{ EXAM_OPTIONS : has
    EXAMS ||--o{ EXAM_ATTEMPTS : attempts
    USERS ||--o{ EXAM_ATTEMPTS : takes
    EXAM_ATTEMPTS ||--o{ EXAM_ANSWERS : answers
    EXAM_QUESTIONS ||--o{ EXAM_ANSWERS : for_question
    EXAM_OPTIONS ||--o{ EXAM_ANSWERS : selected_option
    EXAM_ATTEMPTS ||--o{ EXAM_VIOLATIONS : records
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ STORED_FILES : uploads
```

## 3. DANH SACH CHI TIET CAC BANG VA TRUONG DU LIEU

Tat ca cac cot thoi gian deu su dung kieu du lieu `TIMESTAMPTZ` va luu theo chuan gio UTC (`timezone('utc', now())`).

### 3.1. Bang `users`
Luu thong tin nguoi dung he thong.
- `id` (BIGSERIAL, PRIMARY KEY)
- `email` (VARCHAR(150), NOT NULL, UNIQUE): Dia chi email dang nhap.
- `password_hash` (VARCHAR(255), NOT NULL): Mat khau ma hoa BCrypt.
- `full_name` (VARCHAR(100), NOT NULL): Ho va ten.
- `role` (VARCHAR(20), NOT NULL): Vai tro (TEACHER, STUDENT, ADMIN).
- `status` (VARCHAR(20), NOT NULL, DEFAULT 'ACTIVE'): Trang thai (ACTIVE, LOCKED, INACTIVE).
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `updated_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.2. Bang `password_reset_tokens`
Luu ma token dat lai mat khau (15 phut het han, ma hoa bamm SHA-256).
- `id` (BIGSERIAL, PRIMARY KEY)
- `user_id` (BIGINT, NOT NULL, FK -> users(id) ON DELETE CASCADE)
- `token_hash` (VARCHAR(255), NOT NULL, UNIQUE)
- `expires_at` (TIMESTAMPTZ, NOT NULL)
- `used` (BOOLEAN, NOT NULL, DEFAULT FALSE)
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.3. Bang `refresh_tokens`
Luu refresh token de duy tri phien dang nhap an toan qua HttpOnly Cookie.
- `id` (BIGSERIAL, PRIMARY KEY)
- `user_id` (BIGINT, NOT NULL, FK -> users(id) ON DELETE CASCADE)
- `token_hash` (VARCHAR(255), NOT NULL, UNIQUE)
- `expires_at` (TIMESTAMPTZ, NOT NULL)
- `revoked` (BOOLEAN, NOT NULL, DEFAULT FALSE)
- `replaced_by_token` (VARCHAR(255), NULL)
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.4. Bang `classes`
Luu thong tin lop hoc do giao vien tao.
- `id` (BIGSERIAL, PRIMARY KEY)
- `code` (VARCHAR(20), NOT NULL, UNIQUE): Ma lop (6-8 ky tu doc duoc).
- `name` (VARCHAR(200), NOT NULL): Ten lop hoc.
- `description` (TEXT, NULL): Mo ta lop hoc.
- `teacher_id` (BIGINT, NOT NULL, FK -> users(id))
- `allow_enrollment` (BOOLEAN, NOT NULL, DEFAULT TRUE): Cho phep hoc sinh tham gia qua ma/QR.
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `updated_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.5. Bang `class_members`
Luu danh sach hoc sinh trong tung lop hoc.
- `id` (BIGSERIAL, PRIMARY KEY)
- `class_id` (BIGINT, NOT NULL, FK -> classes(id) ON DELETE CASCADE)
- `student_id` (BIGINT, NOT NULL, FK -> users(id) ON DELETE CASCADE)
- `joined_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- UNIQUE CONSTRAINT: (class_id, student_id)

### 3.6. Bang `conversations`
Luu phien hoi thoai 1-1 giua hai thanh vien trong cung mot lop hoc.
- `id` (BIGSERIAL, PRIMARY KEY)
- `class_id` (BIGINT, NOT NULL, FK -> classes(id) ON DELETE CASCADE)
- `user_one_id` (BIGINT, NOT NULL, FK -> users(id))
- `user_two_id` (BIGINT, NOT NULL, FK -> users(id))
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `updated_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- UNIQUE CONSTRAINT: (class_id, user_one_id, user_two_id) voi dieu kien user_one_id < user_two_id.

### 3.7. Bang `stored_files`
Metadata quan ly file luu tren Supabase Storage (hoac local storage o dev).
- `id` (BIGSERIAL, PRIMARY KEY)
- `file_uuid` (VARCHAR(64), NOT NULL, UNIQUE): Dinh danh UUID duy nhat cua file.
- `original_name` (VARCHAR(255), NOT NULL): Ten file goc khi nguoi dung upload.
- `storage_path` (VARCHAR(500), NOT NULL): Duong dan object trong Supabase Storage bucket.
- `mime_type` (VARCHAR(100), NOT NULL): MIME type duoc xac thuc qua magic bytes.
- `file_size` (BIGINT, NOT NULL): Dung luong file (bytes).
- `uploader_id` (BIGINT, NOT NULL, FK -> users(id))
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.8. Bang `messages`
Luu tin nhan van ban trong hoi thoai 1-1 theo lop.
- `id` (BIGSERIAL, PRIMARY KEY)
- `conversation_id` (BIGINT, NOT NULL, FK -> conversations(id) ON DELETE CASCADE)
- `sender_id` (BIGINT, NOT NULL, FK -> users(id))
- `content` (TEXT, NOT NULL)
- `is_read` (BOOLEAN, NOT NULL, DEFAULT FALSE)
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.9. Bang `message_attachments`
Luu file dinh kem cua tung tin nhan.
- `id` (BIGSERIAL, PRIMARY KEY)
- `message_id` (BIGINT, NOT NULL, FK -> messages(id) ON DELETE CASCADE)
- `file_id` (BIGINT, NOT NULL, FK -> stored_files(id) ON DELETE CASCADE)

### 3.10. Bang `assignments`
Luu bai tap do giao vien giao cho lop.
- `id` (BIGSERIAL, PRIMARY KEY)
- `class_id` (BIGINT, NOT NULL, FK -> classes(id) ON DELETE CASCADE)
- `teacher_id` (BIGINT, NOT NULL, FK -> users(id))
- `title` (VARCHAR(255), NOT NULL)
- `description` (TEXT, NULL)
- `attachment_file_id` (BIGINT, NULL, FK -> stored_files(id))
- `start_time` (TIMESTAMPTZ, NOT NULL)
- `end_time` (TIMESTAMPTZ, NOT NULL)
- `allow_late_submission` (BOOLEAN, NOT NULL, DEFAULT TRUE)
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `updated_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.11. Bang `assignment_submissions`
Luu bai nop cua hoc sinh.
- `id` (BIGSERIAL, PRIMARY KEY)
- `assignment_id` (BIGINT, NOT NULL, FK -> assignments(id) ON DELETE CASCADE)
- `student_id` (BIGINT, NOT NULL, FK -> users(id))
- `file_id` (BIGINT, NOT NULL, FK -> stored_files(id))
- `submitted_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `is_late` (BOOLEAN, NOT NULL, DEFAULT FALSE)
- `score` (NUMERIC(5,2), NULL): Diem so (0.00 den 10.00).
- `feedback` (TEXT, NULL): Nhan xet cua giao vien.
- `graded_at` (TIMESTAMPTZ, NULL)
- `graded_by` (BIGINT, NULL, FK -> users(id))
- UNIQUE CONSTRAINT: (assignment_id, student_id)

### 3.12. Bang `grade_history`
Luu nhat ky lich su sua diem bai tap.
- `id` (BIGSERIAL, PRIMARY KEY)
- `submission_id` (BIGINT, NOT NULL, FK -> assignment_submissions(id) ON DELETE CASCADE)
- `graded_by` (BIGINT, NOT NULL, FK -> users(id))
- `old_score` (NUMERIC(5,2), NULL)
- `new_score` (NUMERIC(5,2), NOT NULL)
- `feedback` (TEXT, NULL)
- `changed_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.13. Bang `exams`
Luu de thi trac nghiem truc tuyen.
- `id` (BIGSERIAL, PRIMARY KEY)
- `class_id` (BIGINT, NOT NULL, FK -> classes(id) ON DELETE CASCADE)
- `teacher_id` (BIGINT, NOT NULL, FK -> users(id))
- `title` (VARCHAR(255), NOT NULL)
- `description` (TEXT, NULL)
- `duration_minutes` (INT, NOT NULL): Thoi gian lam bai (phut).
- `start_time` (TIMESTAMPTZ, NOT NULL): Thoi diem mo de.
- `end_time` (TIMESTAMPTZ, NOT NULL): Thoi diem dong de.
- `shuffle_questions` (BOOLEAN, NOT NULL, DEFAULT TRUE)
- `shuffle_options` (BOOLEAN, NOT NULL, DEFAULT TRUE)
- `max_violations` (INT, NOT NULL, DEFAULT 3): So lan vi pham toi da truoc khi tu dong nop.
- `enable_proctoring` (BOOLEAN, NOT NULL, DEFAULT TRUE)
- `show_score_immediately` (BOOLEAN, NOT NULL, DEFAULT TRUE)
- `status` (VARCHAR(20), NOT NULL, DEFAULT 'DRAFT'): DRAFT, PUBLISHED, CLOSED.
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `updated_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.14. Bang `exam_questions`
Luu cau hoi trac nghiem trong de thi.
- `id` (BIGSERIAL, PRIMARY KEY)
- `exam_id` (BIGINT, NOT NULL, FK -> exams(id) ON DELETE CASCADE)
- `question_order` (INT, NOT NULL)
- `content` (TEXT, NOT NULL)
- `score` (NUMERIC(5,2), NOT NULL, DEFAULT 1.00)
- `explanation` (TEXT, NULL)

### 3.15. Bang `exam_options`
Luu cac dap an lua chon cua tung cau hoi.
- `id` (BIGSERIAL, PRIMARY KEY)
- `question_id` (BIGINT, NOT NULL, FK -> exam_questions(id) ON DELETE CASCADE)
- `option_label` (VARCHAR(10), NOT NULL): A, B, C, D...
- `content` (TEXT, NOT NULL)
- `is_correct` (BOOLEAN, NOT NULL, DEFAULT FALSE)

### 3.16. Bang `exam_attempts`
Luu phien lam bai thi cua hoc sinh.
- `id` (BIGSERIAL, PRIMARY KEY)
- `exam_id` (BIGINT, NOT NULL, FK -> exams(id) ON DELETE CASCADE)
- `student_id` (BIGINT, NOT NULL, FK -> users(id))
- `started_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- `submitted_at` (TIMESTAMPTZ, NULL)
- `total_score` (NUMERIC(5,2), NULL)
- `correct_answers_count` (INT, NULL)
- `wrong_answers_count` (INT, NULL)
- `unanswered_count` (INT, NULL)
- `violations_count` (INT, NOT NULL, DEFAULT 0)
- `status` (VARCHAR(20), NOT NULL, DEFAULT 'IN_PROGRESS'): IN_PROGRESS, SUBMITTED, AUTO_SUBMITTED_VIOLATION, AUTO_SUBMITTED_TIMEOUT.
- UNIQUE CONSTRAINT: (exam_id, student_id)

### 3.17. Bang `exam_answers`
Luu dap an nhap va dap an da chon cua hoc sinh trong phien thi.
- `id` (BIGSERIAL, PRIMARY KEY)
- `attempt_id` (BIGINT, NOT NULL, FK -> exam_attempts(id) ON DELETE CASCADE)
- `question_id` (BIGINT, NOT NULL, FK -> exam_questions(id) ON DELETE CASCADE)
- `selected_option_id` (BIGINT, NULL, FK -> exam_options(id))
- `updated_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))
- UNIQUE CONSTRAINT: (attempt_id, question_id)

### 3.18. Bang `exam_violations`
Luu chi tiet su kien vi pham giam sat duoc day tu client va server ghi nhan.
- `id` (BIGSERIAL, PRIMARY KEY)
- `attempt_id` (BIGINT, NOT NULL, FK -> exam_attempts(id) ON DELETE CASCADE)
- `violation_type` (VARCHAR(50), NOT NULL): FULLSCREEN_EXIT, TAB_SWITCH, WINDOW_BLUR, MULTIPLE_SCREENS, KEYBOARD_SHORTCUT, CONTEXT_MENU, DEVTOOLS_SUSPECT, OTHER.
- `details` (TEXT, NULL)
- `occurred_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

### 3.19. Bang `notifications`
Luu thong bao he thong gui toi nguoi dung.
- `id` (BIGSERIAL, PRIMARY KEY)
- `user_id` (BIGINT, NOT NULL, FK -> users(id) ON DELETE CASCADE)
- `title` (VARCHAR(200), NOT NULL)
- `content` (TEXT, NOT NULL)
- `link` (VARCHAR(500), NULL)
- `is_read` (BOOLEAN, NOT NULL, DEFAULT FALSE)
- `created_at` (TIMESTAMPTZ, NOT NULL, DEFAULT timezone('utc', now()))

## 4. CHI MUC (INDEXES) QUAN TRONG

Nham toi uu hieu nang truy van trong thuc te, cac chi muc duoc tao nhu sau:
- `idx_users_email`: Tren `users(email)`.
- `idx_class_members_class_student`: Tren `class_members(class_id, student_id)`.
- `idx_messages_conversation_created`: Tren `messages(conversation_id, created_at DESC)` giup phan trang va cuon tin nhan cu.
- `idx_assignment_submissions_assign`: Tren `assignment_submissions(assignment_id)`.
- `idx_exam_attempts_exam_student`: Tren `exam_attempts(exam_id, student_id)`.
- `idx_exam_answers_attempt`: Tren `exam_answers(attempt_id)`.
- `idx_exam_violations_attempt`: Tren `exam_violations(attempt_id, occurred_at DESC)`.
- `idx_notifications_user_unread`: Tren `notifications(user_id, is_read, created_at DESC)`.

## 5. HUONG DAN CAU HINH TREN SUPABASE DASHBOARD

### 5.1. Bat RLS va ngan chan PostgREST Data API
He thong nay tuan thu nghiem ngat nguyen tac: Toan bo giao tiep, xac thuc va nghiep vu deu chay qua Spring Boot Backend. Trinh duyet khong bao gio goi truc tiep vao Database cua Supabase.

1. Dang nhap Supabase Dashboard > Chon Project cua ban.
2. Vao muc **Project Settings** > **API**.
3. Tai phan **Data API Settings**, tat hoac khong public PostgREST anonymous key cho nguoi dung ben ngoai.
4. Chay SQL de bat Row Level Security (RLS) cho tat ca cac bang de chan truy cap tu PostgREST:
```sql
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE password_reset_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE classes ENABLE ROW LEVEL SECURITY;
ALTER TABLE class_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE conversations ENABLE ROW LEVEL SECURITY;
ALTER TABLE messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE message_attachments ENABLE ROW LEVEL SECURITY;
ALTER TABLE assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE assignment_submissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE grade_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE exams ENABLE ROW LEVEL SECURITY;
ALTER TABLE exam_questions ENABLE ROW LEVEL SECURITY;
ALTER TABLE exam_options ENABLE ROW LEVEL SECURITY;
ALTER TABLE exam_attempts ENABLE ROW LEVEL SECURITY;
ALTER TABLE exam_answers ENABLE ROW LEVEL SECURITY;
ALTER TABLE exam_violations ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE stored_files ENABLE ROW LEVEL SECURITY;
```
Backend Spring Boot ket noi qua role `postgres` (Superuser / Database Owner) qua cong Session Pooler 5432, do do RLS tren khong anh huong toi backend, nhung se chan 100% moi truy van bat hop phap neu co ai co gang do PostgREST API.

### 5.2. Tao Bucket Supabase Storage Private
1. Vao muc **Storage** tren thanh menu trai cua Supabase Dashboard.
2. Nhan **New bucket**.
3. Dat ten bucket: `app-files`.
4. Muc **Public bucket**: De tat (OFF). Bucket phai la PRIVATE.
5. Luu cau hinh bucket.
6. Service Role Key duoc lay tai **Project Settings** > **API** > muc `service_role secret` de dien vao bien `SUPABASE_SERVICE_ROLE_KEY` tren Render Backend.
