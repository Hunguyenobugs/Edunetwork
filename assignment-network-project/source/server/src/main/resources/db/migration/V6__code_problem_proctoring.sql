-- V6__code_problem_proctoring.sql

ALTER TABLE code_problems
    ADD COLUMN IF NOT EXISTS enable_proctoring BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE code_problems
    ADD COLUMN IF NOT EXISTS max_violations INT NOT NULL DEFAULT 3;

CREATE TABLE IF NOT EXISTS code_violations (
    id BIGSERIAL PRIMARY KEY,
    problem_id BIGINT NOT NULL REFERENCES code_problems(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    violation_type VARCHAR(50) NOT NULL,
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_code_violations_problem_student ON code_violations(problem_id, student_id);
