-- V2__seed_initial_data.sql
-- Seed du lieu ban dau cho he thong: 1 Giao vien, 3 Hoc sinh, 1 Lop hoc, 1 De thi mau, 1 Bai tap mau
-- Mat khau mac dinh cho tat ca tai khoan: Password123@

-- 1. Tao nguoi dung
INSERT INTO users (id, email, password_hash, full_name, role, status, created_at, updated_at) VALUES
(1, 'teacher1@edunetwork.vn', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Nguyen Van Giao Vien', 'TEACHER', 'ACTIVE', timezone('utc', now()), timezone('utc', now())),
(2, 'student1@edunetwork.vn', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Tran Thi Hoc Sinh A', 'STUDENT', 'ACTIVE', timezone('utc', now()), timezone('utc', now())),
(3, 'student2@edunetwork.vn', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Le Van Hoc Sinh B', 'STUDENT', 'ACTIVE', timezone('utc', now()), timezone('utc', now())),
(4, 'student3@edunetwork.vn', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Pham Thi Hoc Sinh C', 'STUDENT', 'ACTIVE', timezone('utc', now()), timezone('utc', now()));

ALTER SEQUENCE users_id_seq RESTART WITH 10;

-- 2. Tao lop hoc
INSERT INTO classes (id, code, name, description, teacher_id, allow_enrollment, created_at, updated_at) VALUES
(1, 'LTM01A', 'Lop Lap Trinh Mang CLC01', 'Lop hoc mon Lap Trinh Mang danh cho sinh vien chat luong cao khoa Cong nghe Thong tin.', 1, TRUE, timezone('utc', now()), timezone('utc', now()));

ALTER SEQUENCE classes_id_seq RESTART WITH 10;

-- 3. Tham gia lop hoc
INSERT INTO class_members (id, class_id, student_id, joined_at) VALUES
(1, 1, 2, timezone('utc', now())),
(2, 1, 3, timezone('utc', now())),
(3, 1, 4, timezone('utc', now()));

ALTER SEQUENCE class_members_id_seq RESTART WITH 10;

-- 4. Tao de thi mau
INSERT INTO exams (id, class_id, teacher_id, title, description, duration_minutes, start_time, end_time, shuffle_questions, shuffle_options, max_violations, enable_proctoring, show_score_immediately, status, created_at, updated_at) VALUES
(1, 1, 1, 'Kiem tra giua ky Lap Trinh Mang', 'De thi trac nghiem truc tuyen giam sat tu dong. Thi sinh can bat toan man hinh va khong chuyen tab.', 45, timezone('utc', now()) - interval '1 hour', timezone('utc', now()) + interval '30 days', FALSE, FALSE, 3, TRUE, TRUE, 'PUBLISHED', timezone('utc', now()), timezone('utc', now()));

ALTER SEQUENCE exams_id_seq RESTART WITH 10;

-- 5. Cau hoi va dap an de thi
-- Cau 1
INSERT INTO exam_questions (id, exam_id, question_order, content, score, explanation) VALUES
(1, 1, 1, 'Giao thuc nao duoc su dung de truyen tai du lieu tin cay tren mang Internet?', 2.00, 'TCP thiet lap lien ket tin cay thong qua co che 3-way handshake.');

INSERT INTO exam_options (id, question_id, option_label, content, is_correct) VALUES
(1, 1, 'A', 'TCP (Transmission Control Protocol)', TRUE),
(2, 1, 'B', 'UDP (User Datagram Protocol)', FALSE),
(3, 1, 'C', 'ICMP (Internet Control Message Protocol)', FALSE),
(4, 1, 'D', 'IP (Internet Protocol)', FALSE);

-- Cau 2
INSERT INTO exam_questions (id, exam_id, question_order, content, score, explanation) VALUES
(2, 1, 2, 'WebSocket su dung cong mac dinh nao cho ket noi bao mat wss:// tren trinh duyet?', 2.00, 'WSS su dung cong tieu chuan 443 cua HTTPS va TLS.');

INSERT INTO exam_options (id, question_id, option_label, content, is_correct) VALUES
(5, 2, 'A', 'Cong 80', FALSE),
(6, 2, 'B', 'Cong 8080', FALSE),
(7, 2, 'C', 'Cong 443', TRUE),
(8, 2, 'D', 'Cong 22', FALSE);

-- Cau 3
INSERT INTO exam_questions (id, exam_id, question_order, content, score, explanation) VALUES
(3, 1, 3, 'Tai sao trinh duyet web khong the truc tiep tao ket noi raw TCP socket?', 2.00, 'Sandbox cua trinh duyet chan raw socket vi ly do an ninh bao mat he thong.');

INSERT INTO exam_options (id, question_id, option_label, content, is_correct) VALUES
(9, 3, 'A', 'Do han che an toan bao mat Sandbox cua trinh duyet', TRUE),
(10, 3, 'B', 'Do he dieu hanh khong cho phep chay mang', FALSE),
(11, 3, 'C', 'Do giao thuc TCP khong tuong thich web', FALSE),
(12, 3, 'D', 'Do trinh duyet chi ho tro duy nhat giao thuc UDP', FALSE);

-- Cau 4
INSERT INTO exam_questions (id, exam_id, question_order, content, score, explanation) VALUES
(4, 1, 4, 'Header nao duoc client gui di de khoi tao nang cap ket noi len WebSocket?', 2.00, 'Client gui Connection: Upgrade va Upgrade: websocket.');

INSERT INTO exam_options (id, question_id, option_label, content, is_correct) VALUES
(13, 4, 'A', 'Connection: keep-alive', FALSE),
(14, 4, 'B', 'Upgrade: websocket', TRUE),
(15, 4, 'C', 'Transfer-Encoding: chunked', FALSE),
(16, 4, 'D', 'Content-Type: application/websocket', FALSE);

-- Cau 5
INSERT INTO exam_questions (id, exam_id, question_order, content, score, explanation) VALUES
(5, 1, 5, 'STOMP over WebSocket hoat dong o tang nao trong mo hinh mang OSI / TCP-IP?', 2.00, 'STOMP la giao thuc dinh dang message chay o tang ung dung (Application Layer).');

INSERT INTO exam_options (id, question_id, option_label, content, is_correct) VALUES
(17, 5, 'A', 'Tang mang (Network Layer)', FALSE),
(18, 5, 'B', 'Tang giao van (Transport Layer)', FALSE),
(19, 5, 'C', 'Tang lien ket du lieu (Data Link Layer)', FALSE),
(20, 5, 'D', 'Tang ung dung (Application Layer)', TRUE);

ALTER SEQUENCE exam_questions_id_seq RESTART WITH 20;
ALTER SEQUENCE exam_options_id_seq RESTART WITH 50;

-- 6. Tao bai tap mau
INSERT INTO assignments (id, class_id, teacher_id, title, description, attachment_file_id, start_time, end_time, allow_late_submission, created_at, updated_at) VALUES
(1, 1, 1, 'Bai tap 01: Lap trinh Echo Server qua Socket TCP', 'Yeu cau: Viet chuong trinh Client-Server truyen nhan file va chuoi ky tu su dung Socket TCP trong Java. Nop file ma nguon hoac bao cao PDF.', NULL, timezone('utc', now()) - interval '1 day', timezone('utc', now()) + interval '14 days', TRUE, timezone('utc', now()), timezone('utc', now()));

ALTER SEQUENCE assignments_id_seq RESTART WITH 10;
