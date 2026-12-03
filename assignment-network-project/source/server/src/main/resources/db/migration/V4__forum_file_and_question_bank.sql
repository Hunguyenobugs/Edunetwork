-- V4__forum_file_and_question_bank.sql

-- 1. Cho phep dinh kem file vao bai viet dien dan
ALTER TABLE forum_posts
    ADD COLUMN IF NOT EXISTS attachment_file_id BIGINT REFERENCES stored_files(id) ON DELETE SET NULL;

-- 2. Ngan hang cau hoi theo tung lop hoc
CREATE TABLE IF NOT EXISTS question_bank_questions (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    created_by BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    score DECIMAL(5, 2) NOT NULL DEFAULT 1.00,
    explanation TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_qbank_questions_class ON question_bank_questions(class_id, created_at DESC);

CREATE TABLE IF NOT EXISTS question_bank_options (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES question_bank_questions(id) ON DELETE CASCADE,
    option_label VARCHAR(5) NOT NULL,
    content TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_qbank_options_question ON question_bank_options(question_id);
