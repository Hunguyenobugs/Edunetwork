# BÀI TẬP LỚN: LẬP TRÌNH MẠNG

## Hệ thống Quản lý Lớp học, Thi Trắc nghiệm Giám sát & Chấm Code Trực tuyến (EDUNETWORK)

---

## 🧑‍💻 THÔNG TIN NHÓM

| STT | Họ và Tên | MSSV | Email | Đóng góp |
|-----|-----------|------|-------|----------|
| 1 | Khương Việt Anh | B23DCCN023 | *(điền email)* | Phụ trách quản lý lớp học (Mã/QR Code), diễn đàn lớp học, giao tiếp thời gian thực qua WebSocket/STOMP, chat 1-1, thông báo, quản lý tệp tin và bài tập tự luận |
| 2 | Nguyễn Chí Hùng | B23DCCN359 | *(điền email)* | Phụ trách ngân hàng câu hỏi (EXAM/PRACTICE, import `.docx`/`.pdf`), thi trắc nghiệm trực tuyến, giám sát thi, thống kê (biểu đồ, xuất CSV) và chấm code trực tuyến qua SSE |
| 3 | Trần Phương Nga | B23DCCN594 | *(điền email)* | Phụ trách kiến trúc hệ thống, hạ tầng, xác thực (JWT + Refresh Token xoay vòng), bảo mật (Rate Limiting, Single-Session), quản lý tài khoản, phân quyền và triển khai hệ thống |

- **Giảng viên hướng dẫn:** TS. Nguyễn Quốc Huy  
- **Nhóm học phần:** 08 — **Nhóm bài tập lớn:** 18  
- **Chủ đề đã đăng ký:** Xây dựng web hỗ trợ thi online và giao bài trực tuyến cho sinh viên và giáo viên sử dụng WebSocket, Server-Sent Events (EDUNETWORK)

---

## 🧠 MÔ TẢ HỆ THỐNG

Hệ thống **EDUNETWORK** được xây dựng theo kiến trúc **Client – Server**, phục vụ 3 vai trò người dùng: **Quản trị viên (ADMIN)**, **Giáo viên (TEACHER)** và **Học sinh/Sinh viên (STUDENT)**.

Hệ thống kết hợp nhiều giao thức mạng để giải quyết đồng bộ các bài toán đào tạo trực tuyến:
- **HTTP/HTTPS RESTful API (JSON & Multipart):** Quản lý tài khoản, lớp học (tạo mã/QR Code), diễn đàn, bài tập tự luận (upload/xem trước/nộp/chấm điểm), ngân hàng câu hỏi, thống kê và xuất báo cáo CSV.
- **WebSocket / STOMP (`/ws`):** Giao tiếp hai chiều thời gian thực cho chat 1-1, thông báo tức thì, theo dõi trạng thái Online/Offline (hỗ trợ đa tab), ép đăng xuất khi phát hiện đăng nhập đa thiết bị (`STUDENT`), và giám sát vi phạm phòng thi.
- **Server-Sent Events – SSE (`text/event-stream`):** Truyền luồng tiến trình biên dịch và chấm từng test case theo thời gian thực khi sinh viên nộp mã nguồn (Java, Python, C++).
- **Xử lý đa luồng & Cô lập tiến trình:** Dùng `ExecutorService` và `ProcessBuilder` để biên dịch/chạy mã nguồn sinh viên trong tiến trình con có giới hạn thời gian (`waitFor`), bộ nhớ (`-Xmx96m`) và kích thước đầu ra.

**Cấu trúc logic tổng quát:**
```text
Client (Web GUI: HTML5/JS/Monaco IDE)
   ├── HTTP/REST (JSON & Multipart) ──────┐
   ├── HTTP SSE (text/event-stream) ──────┼──▶ Server (Java 21 / Spring Boot 3.3.5) ──▶ PostgreSQL + File Storage
   └── WebSocket / STOMP (/ws) ───────────┘                                          └──▶ ProcessBuilder Sandbox
```

**Sơ đồ hệ thống:**

![System Diagram](./statics/diagram.png)

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ / Thư viện | Ghi chú |
|------------|----------------------|---------|
| Server | Java 21 LTS + Spring Boot 3.3.5 | Spring Web, Security, Data JPA, WebSocket (STOMP), Validation |
| Client | HTML5, CSS3, JavaScript ES Modules | Giao tiếp Fetch API, STOMP over WebSocket thuần, Monaco Editor `0.52.2` |
| Database | PostgreSQL 15+ & Flyway | Lưu trữ dữ liệu quan hệ (24 bảng, 7 file migration `V1`–`V7`) |
| Bảo mật | JJWT `0.12.6` + BCrypt | Access Token (RAM), Refresh Token (HttpOnly Cookie xoay vòng), Single-Session, Rate Limiting |
| Xử lý tài liệu & QR | Apache POI `5.3.0`, PDFBox `3.0.3`, Google ZXing `3.5.3` | Import câu hỏi từ `.docx`/`.pdf`, tạo và giải mã ảnh QR |
| Lưu trữ tệp tin | Local Storage / Supabase Storage | Chuyển đổi linh hoạt qua `@ConditionalOnExpression` và `HttpClient` |
| Triển khai | Docker & Docker Compose | Multi-stage build, chạy local (Docker) và cloud (Render + Supabase) |

---

## 🚀 HƯỚNG DẪN CHẠY DỰ ÁN

### 1. Clone repository
```bash
git clone <repository-url>
cd assignment-network-project
```

### 2. Chạy toàn bộ hệ thống bằng Docker Compose (Khuyên dùng)
```bash
cd source
docker compose up --build
```
- **Client (Web GUI):** `http://localhost:3000`
- **Server (REST API & WebSocket):** `http://localhost:8080`
- **PostgreSQL:** `localhost:5432` (`edunetwork_db`)

### 3. Hoặc chạy riêng Server & Client (Local Dev)
**Chạy Server:**
```bash
cd source/server
mvn spring-boot:run
```

**Chạy Client:**
```bash
cd source/client
# Mở bằng Nginx, Live Server hoặc Python HTTP server tại port 3000:
python -m http.server 3000
```

### 4. Kiểm thử nhanh
```bash
# Kiểm tra trạng thái Server
curl http://localhost:8080/api/health

# Chạy unit test ở Server
cd source/server
mvn test
```

---

## 🔗 GIAO TIẾP (GIAO THỨC SỬ DỤNG)

| Endpoint / Kênh | Protocol | Method / Frame | Input | Output |
|-----------------|----------|----------------|-------|--------|
| `/api/health` | HTTP/1.1 | `GET` | — | `{"status":"UP","service":"edunetwork-backend"}` |
| `/api/auth/login` | HTTP/1.1 | `POST` | `{"email","password"}` | `{"accessToken","tokenType":"Bearer","user":{...}}` + `Set-Cookie: refreshToken` |
| `/api/files/upload` | HTTP/1.1 | `POST` (`multipart/form-data`) | `file`, `folder` | `{"id","fileUuid","originalName","mimeType","fileSize"}` |
| `/api/files/{identifier}?view=true` | HTTP/1.1 | `GET` | `id` hoặc `fileUuid` | Binary stream (`inline` để xem trước hoặc `attachment` để tải về) |
| `/api/classes/join` | HTTP/1.1 | `POST` | `{"code":"QPTCK7"}` | `ClassResponse` (thông tin lớp vừa tham gia) |
| `/api/classes/decode-qr` | HTTP/1.1 | `POST` (`multipart/form-data`) | `file` (ảnh QR) | `{"text":".../join.html?code=..."}` |
| `/api/forum/posts` | HTTP/1.1 | `GET` / `POST` | `classId` / `{"classId","title","content","attachmentFileId"}` | Danh sách / chi tiết `PostResponse` (bài ghim lên đầu) |
| `/api/assignments/{id}/submit` | HTTP/1.1 | `POST` | `{"fileId":123}` | `SubmissionDto` (`isLate`, `submittedAt`, `fileUuid`) |
| `/api/exams/{id}/start` | HTTP/1.1 | `POST` | `id` đề thi | `ExamStartResponse` (đề thi đã trộn, ẩn đáp án đúng) |
| `/api/code-judge/problems/{id}/submit-stream` | HTTP/1.1 (SSE) | `POST` (`text/event-stream`) | `{"language":"JAVA","sourceCode":"..."}` | Chuỗi sự kiện: `status` → `compile` → `testcase` (1..N) → `done` |
| `/ws` (`/app/chat.send`) | WebSocket / STOMP | `CONNECT`, `SUBSCRIBE`, `SEND` | `{"conversationId","content","attachmentFileId"}` | Push `MESSAGE` tới `/topic/conversation.{id}` và `/user/queue/messages` |
| `/ws` (`/user/queue/notifications`, `/topic/presence`) | WebSocket / STOMP | `SUBSCRIBE` / `MESSAGE` | — | Thông báo real-time & trạng thái `{"userId","online":true\|false}` |

---

## 📊 KẾT QUẢ THỰC NGHIỆM

Hệ thống đã được kiểm thử đầy đủ trên môi trường Local (Docker Compose) và triển khai thử nghiệm trên Cloud (Render + Supabase):
- **Xác thực & Bảo mật:** Hoạt động ổn định cơ chế xoay vòng Refresh Token (HttpOnly Cookie), Rate Limiting chống brute-force và tự động đẩy sự kiện `FORCE_LOGOUT` qua WebSocket khi tài khoản `STUDENT` đăng nhập trên thiết bị thứ hai.
- **Lớp học, Diễn đàn & Bài tập:** Tạo/tham gia lớp bằng mã 6 ký tự hoặc ảnh QR Code (ZXing); ghim bài viết diễn đàn; upload và xem trước tệp (ảnh, PDF, text/code) trực tiếp trên trình duyệt; chấm điểm bài tập tự luận có lưu lịch sử chỉnh sửa điểm (`grade_history`).
- **Giao tiếp thời gian thực (WebSocket/STOMP):** Tin nhắn chat 1-1, thông báo hệ thống, trạng thái Online/Offline đa tab và bảng cảnh báo vi phạm phòng thi cập nhật tức thì không cần tải lại trang.
- **Thi trực tuyến & Chấm code (SSE):** Hỗ trợ thi trắc nghiệm có giám sát (tự động lưu nháp, tự động nộp khi hết giờ hoặc vượt ngưỡng vi phạm), biên dịch và stream kết quả từng test case qua SSE với tiến trình `ProcessBuilder` cô lập.

---

## 🧩 CẤU TRÚC DỰ ÁN

```text
assignment-network-project/
├── README.md
├── statics/
│   ├── diagram.png
│   ├── logo.png
│   └── dataset_sample.csv
└── source/
    ├── .env.example
    ├── .gitignore
    ├── docker-compose.yml
    ├── client/
    │   ├── README.md
    │   ├── Dockerfile
    │   ├── index.html
    │   ├── css/
    │   ├── nginx/
    │   ├── pages/                 # Các trang giao diện (login, classes, class-detail, chat, exam-take, code-exam, grading, statistics, admin...)
    │   └── js/
    │       ├── api/               # Gọi REST API (client.js, auth.js, class.js, forum.js, assignment.js, chat.js, exam.js, code-judge.js...)
    │       ├── components/        # navbar.js, modal.js, chart.js
    │       ├── proctor/           # Giám sát phòng thi (proctor.js)
    │       ├── utils/             # file-preview.js, auth-guard.js, toast.js...
    │       └── ws/                # STOMP over WebSocket client (stomp-client.js)
    └── server/
        ├── README.md
        ├── Dockerfile
        ├── pom.xml
        └── src/main/
            ├── java/com/network/project/
            │   ├── config/        # SecurityConfig, WebSocketConfig, RateLimitFilter, CorsConfig...
            │   ├── controller/    # REST Controllers & WebSocketChatController
            │   ├── dto/           # Request/Response DTOs
            │   ├── entity/        # JPA Entities (24 bảng)
            │   ├── exception/     # GlobalExceptionHandler & Custom Exceptions
            │   ├── repository/    # Spring Data JPA Repositories
            │   ├── security/      # JwtTokenProvider, JwtAuthenticationFilter, WebSocketChannelInterceptor, WebSocketPresenceEventListener
            │   └── service/       # Business Logic (ClassService, ForumService, ChatService, FileStorageService, AssignmentService, ExamService, CodeJudgeService...)
            └── resources/
                └── db/migration/  # Flyway SQL scripts (V1__init_schema.sql .. V7__code_exams_multi_problem.sql)
```

---

## 🧩 HƯỚNG PHÁT TRIỂN THÊM

- [ ] Nâng cấp sandbox chấm code ở mức nhân hệ điều hành (`nsjail` / Docker worker queue) và mở rộng thêm các ngôn ngữ (JavaScript/Node.js, Go).
- [ ] Nâng cấp WebSocket Broker sang RabbitMQ hoặc Redis Pub/Sub để hỗ trợ mở rộng đa máy chủ Backend (Horizontal Scaling).
- [ ] Tích hợp giám sát phòng thi nâng cao qua Webcam (AI Proctoring / nhận diện khuôn mặt).
- [ ] Ứng dụng AI hỗ trợ gợi ý nhận xét, chấm bài tự luận và phân tích tiến độ học tập dài hạn của sinh viên.

---

## 📝 GHI CHÚ

- Chức năng chống đăng nhập đa thiết bị (`Single-Session Enforcement`) được áp dụng cho tài khoản `STUDENT`.
- Khi chạy local qua `docker-compose.yml`, tệp tin tải lên được lưu tại thư mục `local-storage/` (kích hoạt `LocalFileStorageService`); khi triển khai Production có cấu hình Supabase, hệ thống tự chuyển sang `SupabaseStorageService`.

---

## 📚 TÀI LIỆU THAM KHẢO

- Spring Boot & Spring WebSocket (STOMP) Documentation: https://docs.spring.io/spring-framework/reference/web/websocket.html
- Server-Sent Events (MDN Web Docs): https://developer.mozilla.org/en-US/docs/Web/API/Server-sent_events
- RFC 6455 – The WebSocket Protocol & STOMP 1.2 Specification
- Google ZXing Documentation, Apache POI & Apache PDFBox Documentation
- JJWT (JSON Web Token for Java): https://github.com/jwtk/jjwt