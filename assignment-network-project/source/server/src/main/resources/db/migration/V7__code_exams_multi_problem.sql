-- V7__code_exams_multi_problem.sql

CREATE TABLE IF NOT EXISTS code_exams (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    teacher_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    allowed_languages VARCHAR(100) NOT NULL DEFAULT 'JAVA,PYTHON',
    enable_proctoring BOOLEAN NOT NULL DEFAULT FALSE,
    max_violations INT NOT NULL DEFAULT 3,
    start_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMPTZ NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL '7 days'),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_code_exams_class ON code_exams(class_id, created_at DESC);

ALTER TABLE code_problems
    ADD COLUMN IF NOT EXISTS code_exam_id BIGINT REFERENCES code_exams(id) ON DELETE CASCADE;

ALTER TABLE code_problems
    ADD COLUMN IF NOT EXISTS problem_order INT NOT NULL DEFAULT 1;

CREATE INDEX IF NOT EXISTS idx_code_problems_exam ON code_problems(code_exam_id, problem_order ASC);

CREATE TABLE IF NOT EXISTS code_exam_attempts (
    id BIGSERIAL PRIMARY KEY,
    code_exam_id BIGINT NOT NULL REFERENCES code_exams(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',
    total_score DECIMAL(6, 2) NOT NULL DEFAULT 0.00,
    max_score DECIMAL(6, 2) NOT NULL DEFAULT 0.00,
    violations_count INT NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ,
    CONSTRAINT uq_code_exam_attempt UNIQUE (code_exam_id, student_id)
);

CREATE INDEX IF NOT EXISTS idx_code_exam_attempts_exam ON code_exam_attempts(code_exam_id);
