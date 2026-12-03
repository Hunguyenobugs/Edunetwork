-- V5__code_judge_practice_bank_session.sql

-- 1. Don phien dang nhap cho tai khoan STUDENT (chong dang nhap da thiet bi)
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS active_session_id VARCHAR(100);

-- 2. Phan tach Ngan hang de thi (EXAM) va Ngan hang on tap (PRACTICE) theo tung lop
ALTER TABLE question_bank_questions
    ADD COLUMN IF NOT EXISTS bank_type VARCHAR(20) NOT NULL DEFAULT 'EXAM';

CREATE INDEX IF NOT EXISTS idx_qbank_class_type ON question_bank_questions(class_id, bank_type, created_at DESC);

-- 3. He thong Cham code truc tuyen (Online Code Judge)
CREATE TABLE IF NOT EXISTS code_problems (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    teacher_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    allowed_languages VARCHAR(100) NOT NULL DEFAULT 'JAVA,PYTHON',
    time_limit_ms INT NOT NULL DEFAULT 2000,
    memory_limit_mb INT NOT NULL DEFAULT 128,
    starter_code TEXT,
    start_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMPTZ NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL '7 days'),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_code_problems_class ON code_problems(class_id, created_at DESC);

CREATE TABLE IF NOT EXISTS code_test_cases (
    id BIGSERIAL PRIMARY KEY,
    problem_id BIGINT NOT NULL REFERENCES code_problems(id) ON DELETE CASCADE,
    test_order INT NOT NULL DEFAULT 1,
    input_data TEXT NOT NULL DEFAULT '',
    expected_output TEXT NOT NULL DEFAULT '',
    score DECIMAL(5, 2) NOT NULL DEFAULT 1.00,
    is_hidden BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_code_test_cases_problem ON code_test_cases(problem_id, test_order ASC);

CREATE TABLE IF NOT EXISTS code_submissions (
    id BIGSERIAL PRIMARY KEY,
    problem_id BIGINT NOT NULL REFERENCES code_problems(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    language VARCHAR(30) NOT NULL,
    source_code TEXT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    passed_tests INT NOT NULL DEFAULT 0,
    total_tests INT NOT NULL DEFAULT 0,
    score DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    max_score DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    execution_time_ms BIGINT NOT NULL DEFAULT 0,
    compile_output TEXT,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_code_submissions_problem ON code_submissions(problem_id, submitted_at DESC);
CREATE INDEX IF NOT EXISTS idx_code_submissions_student ON code_submissions(problem_id, student_id, submitted_at DESC);
