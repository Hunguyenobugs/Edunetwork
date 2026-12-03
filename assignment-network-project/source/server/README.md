# BACKEND SPRING BOOT - EDUNETWORK

Thu muc: source/server/

## 1. TONG QUAN VA CONG NGHE

Module backend phu trach toan bo logic nghiep vu, bao mat, luu tru va truyen thong mang cua he thong Edunetwork.

- Ngon ngu va Framework: Java 21+ / Spring Boot 3.3.5, Maven 3.9.x
- Spring Security: Xac thuc stateless bang JWT, Refresh token xoay vong trong cookie HttpOnly (SameSite=None).
- Spring Data JPA & Hibernate: Tuong tac co so du lieu PostgreSQL, quan ly migration bang Flyway.
- Spring WebSocket & STOMP: Chat 1-1 theo lop, giam sat phong thi thoi gian thuc, thong bao.
- Xu ly file: Apache POI (DOCX), Apache PDFBox (PDF), ZXing (Ma QR).
- Luu tru dam may: Supabase Storage REST API qua Java HttpClient (khong dung SDK ben ngoai de giam nhe dung luong).
- Tai lieu API: springdoc-openapi Swagger UI (chi bat o profile dev).

## 2. BIEN MOI TRUONG

| Ten bien | Y nghia | Gia tri mac dinh / Vi du |
|---|---|---|
| SPRING_PROFILES_ACTIVE | Profile kich hoat | dev hoac prod |
| PORT | Cong lang nghe | 8080 |
| SPRING_DATASOURCE_URL | JDBC URL PostgreSQL | jdbc:postgresql://localhost:5432/edunetwork_db |
| SPRING_DATASOURCE_USERNAME | Ten dang nhap DB | postgres |
| SPRING_DATASOURCE_PASSWORD | Mat khau DB | postgres |
| JWT_SECRET | Khoa bi mat ky JWT (>= 32 byte) | super_secret_jwt_key_example_123456789 |
| JWT_ACCESS_TTL_MINUTES | Thoi gian song Access Token | 15 (phut) |
| JWT_REFRESH_TTL_DAYS | Thoi gian song Refresh Token | 7 (ngay) |
| APP_FRONTEND_URL | URL Frontend client | http://localhost:3000 |
| APP_CORS_ALLOWED_ORIGINS | Danh sach origin hop le CORS | http://localhost:3000 |
| SUPABASE_URL | URL du an Supabase | https://xxx.supabase.co |
| SUPABASE_SERVICE_ROLE_KEY | Service Role Key cua Supabase | eyJhbGci... |
| SUPABASE_BUCKET | Ten private bucket | app-files |
| EMAIL_PROVIDER | Co che gui email | logging (dev) hoac resend (prod) |
| EMAIL_API_KEY | API Key Resend | re_xxx |
| EMAIL_FROM | Email nguoi gui | noreply@domain.com |

## 3. DANH SACH REST API ENDPOINTS

Tat ca endpoint yeu cau xac thuc qua HTTP Header: `Authorization: Bearer <accessToken>`, ngoai tru cac endpoint cong khai.

### 3.1. He thong va Xac thuc (Auth)
- `GET /api/health` [Public]: Kiem tra trang thai song cua dich vu (Render health check).
- `POST /api/auth/register` [Public]: Dang ky tai khoan moi (TEACHER hoac STUDENT).
- `POST /api/auth/login` [Public]: Dang nhap, tra ve access token va set HttpOnly cookie refreshToken.
- `POST /api/auth/refresh` [Public]: Cap access token moi thong qua refreshToken tu cookie.
- `POST /api/auth/logout` [Authenticated]: Thu hoi refreshToken va xoa cookie.

### 3.2. Nguoi dung va Thong bao (Users)
- `GET /api/users/me`: Lay thong tin ca nhan cua nguoi dung dang dang nhap.
- `PUT /api/users/me`: Cap nhat ho va ten.
- `POST /api/users/change-password`: Doi mat khau.
- `GET /api/users/notifications`: Lay danh sach thong bao ca nhan (co phan trang).
- `POST /api/users/notifications/read-all`: Danh dau da doc tat ca thong bao.

### 3.3. Quan ly lop hoc (Classes)
- `GET /api/classes`: Lay danh sach lop hoc (Giao vien: lop da tao; Hoc sinh: lop da tham gia).
- `POST /api/classes` [TEACHER]: Tao lop hoc moi, tu sinh ma lop duy nhat.
- `GET /api/classes/{id}`: Xem chi tiet lop hoc, danh sach giao vien, hoc sinh, ma QR va link tham gia.
- `PUT /api/classes/{id}` [TEACHER]: Chinh sua ten va mo ta lop hoc.
- `POST /api/classes/join` [STUDENT]: Tham gia lop hoc bang ma lop (hoac qua QR code).
- `POST /api/classes/{id}/toggle-enrollment` [TEACHER]: Bat hoac tat cho phep hoc sinh moi tham gia.
- `DELETE /api/classes/{id}/students/{studentId}` [TEACHER]: Xoa hoc sinh khoi lop hoc.

### 3.4. Hoi thoai va Tin nhan (Chat)
- `POST /api/chat/conversations`: Mo hoac tao phien hoi thoai 1-1 giua hai nguoi trong lop.
- `GET /api/chat/classes/{classId}/conversations`: Danh sach cac cuoc hoi thoai cua nguoi dung trong lop.
- `GET /api/chat/conversations/{id}/messages`: Lay lich su tin nhan cua hoi thoai (phan trang cuon len).
- `POST /api/chat/messages`: Gui tin nhan van ban hoac file dinh kem.
- `POST /api/chat/conversations/{id}/read`: Danh dau da doc tin nhan trong hoi thoai.

### 3.5. Bai tap (Assignments)
- `POST /api/assignments` [TEACHER]: Giao bai tap moi cho lop hoc.
- `GET /api/assignments/classes/{classId}`: Lay danh sach bai tap trong lop.
- `GET /api/assignments/{id}`: Xem chi tiet bai tap va bai nop ca nhan.
- `POST /api/assignments/{id}/submit` [STUDENT]: Nop bai tap (hoac sua bai nop truoc han).
- `GET /api/assignments/{id}/submissions` [TEACHER]: Xem danh sach tat ca bai nop cua lop.
- `POST /api/assignments/submissions/{id}/grade` [TEACHER]: Cham diem hoac sua diem bai tap, luu nhat ky.

### 3.6. De thi va Giam sat thi (Exams & Proctoring)
- `POST /api/exams` [TEACHER]: Tao de thi trac nghiem thu cong.
- `POST /api/exams/preview-file` [TEACHER]: Doc file DOCX/PDF de xem truoc danh sach cau hoi.
- `GET /api/exams/classes/{classId}`: Danh sach de thi theo lop.
- `POST /api/exams/{id}/start` [STUDENT]: Bat dau lam bai thi hoac khoi phuc phien thi dang do.
- `POST /api/exams/{id}/draft` [STUDENT]: Luu nhap cau tra loi len server.
- `POST /api/exams/{id}/violation` [STUDENT]: Day su kien vi pham giam sat phong thi len server.
- `POST /api/exams/{id}/submit` [STUDENT]: Nop bai thi va cham diem ngay lap tuc.
- `GET /api/exams/{id}/statistics` [TEACHER]: Xem thong ke chi tiet, pho diem, ty le dung tung cau.
- `GET /api/exams/{id}/export-csv` [TEACHER]: Xuat file CSV ket qua thi cua ca lop.

### 3.7. Luu tru file (Files)
- `POST /api/files/upload`: Upload file multipart (kiem tra magic bytes va dung luong).
- `GET /api/files/{uuid}`: Tai xuong noi dung file qua stream.

## 4. DAC TA WEBSOCKET (STOMP OVER WEBSOCKET)

- Endpoint ket noi: `/ws` (ho tro ca WebSocket thuan va SockJS fallback).
- Header xac thuc o lenh STOMP CONNECT:
  ```
  Authorization: Bearer <accessToken>
  ```
  (Khong truyen token tren URL query string vi ly do an toan).

- Cac kenh dang ky (Subscribe Destinations):
  1. `/topic/conversation.{conversationId}`: Nhan tin nhan thoi gian thuc trong phong chat 1-1.
  2. `/topic/exam.{examId}.violations`: Giao vien lang nghe su kien vi pham phong thi theo thoi gian thuc.
  3. `/user/queue/messages`: Nguoi dung nhan thong bao khi co tin nhan moi tu nguoi khac.
  4. `/user/queue/notifications`: Nguoi dung nhan thong bao he thong (co diem, co bai tap moi).

- Cac kenh gui tin (Send Destinations):
  1. `/app/chat.send`: Gui tin nhan chat nhanh qua WebSocket.
  2. `/app/exam.{examId}.violation`: Gui su kien vi pham phong thi qua WebSocket.

## 5. HUONG DAN CHAY VA KIEM THU LOCAL

```bash
# Di chuyen vao thu muc server
cd source/server

# Chay kiem thu Unit Test
mvn test

# Build dong goi file JAR
mvn clean package -DskipTests

# Chay truc tiep bang Spring Boot
mvn spring-boot:run
```
