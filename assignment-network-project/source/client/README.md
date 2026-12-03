# FRONTEND CLIENT - EDUNETWORK

Thu muc: source/client/

## 1. TONG QUAN CONG NGHE

Giao dien nguoi dung he thong Edunetwork duoc xay dung hoan toan bang cong nghe Web tieu chuan (Vanilla Web):
- HTML5 ngu nghia (Semantic HTML)
- CSS3 thuan: Khong dung framework CSS, quan ly mau sac thong nhat qua CSS Variables tai `css/style.css`
- JavaScript thuan (ES Modules): To chuc module hoa theo tieu chuan hien dai, khong su dung framework (React/Vue/Angular)
- Web APIs tan dung toi da: Fullscreen API, Page Visibility API, Window Management API, BarcodeDetector API, HTML5 Canvas API
- WebSocket thuan: Giao thuc STOMP over WebSocket ho tro tu dong ket noi lai bang Exponential Backoff va Heartbeat

## 2. CAU TRUC THU MUC CLIENT

```
client/
├── README.md                # Tai lieu module frontend
├── nginx/default.conf       # Cau hinh Nginx Reverse Proxy (chi dung cho local Docker Compose)
├── Dockerfile               # Dockerfile Nginx (chi dung cho local Docker Compose)
├── index.html               # Trang chu dieu huong
├── css/
│   └── style.css            # File stylesheet dung chung cho toan he thong
├── js/
│   ├── config.js            # Cau hinh dia chi API_BASE_URL va WS_BASE_URL
│   ├── api/                 # Module giao tiep HTTP REST API
│   │   ├── client.js        # HTTP client loi, tu dong refresh token khi gap 401
│   │   ├── auth.js          # Dang nhap, dang ky, doi mat khau, quen mat khau
│   │   ├── class.js         # Quan ly lop hoc, thanh vien, QR tham gia lop
│   │   ├── chat.js          # Gui tin nhan, upload file dinh kem, danh dau da doc
│   │   ├── exam.js          # Tao de thi, lam bai, luu nhap, nop bai, thong ke
│   │   └── assignment.js    # Giao bai tap, nop bai, cham diem, sua diem
│   ├── ws/
│   │   └── stomp-client.js  # STOMP WebSocket client thuan ES Module
│   ├── proctor/
│   │   └── proctor.js       # Module giam sat phong thi truc tuyen
│   ├── components/
│   │   ├── navbar.js        # Thanh menu dieu huong phan theo vai tro
│   │   ├── modal.js         # Hop thoai xac nhan thao tac
│   │   └── chart.js         # Ve bieu do pho diem va ty le dung bang Canvas thuan
│   └── utils/
│       ├── auth-guard.js    # Kiem tra dang nhap va phan quyen khi vao trang
│       ├── date.js          # Format thoi gian tieng Viet va dong ho dem nguoc
│       └── toast.js         # Thong bao pop-up noi
└── pages/
    ├── login.html           # Dang nhap
    ├── register.html        # Dang ky tai khoan
    ├── join.html            # Tham gia lop qua ma code hoac quet QR
    ├── dashboard.html       # Bang dieu khien tong quan
    ├── classes.html         # Danh sach lop hoc va tao lop
    ├── class-detail.html    # Chi tiet lop (bai tap, de thi, dien dan, thanh vien, QR)
    ├── chat.html            # Phong chat 1-1 thoi gian thuc theo lop
    ├── exam-create.html     # Tao de thi trac nghiem (nhap tay hoac import DOCX/PDF)
    ├── exam-take.html       # Phong thi truc tuyen giam sat toan man hinh
    ├── assignment-create.html # Giao bai tap cho lop
    ├── assignment-detail.html # Xem de bai va hoc sinh nop file
    ├── grading.html         # Giao vien cham diem va sua diem
    ├── statistics.html      # Thong ke pho diem, ty le dung tung cau, xuat CSV
    └── profile.html         # Ho so ca nhan va doi mat khau
```

## 3. CAU HINH KET NOI BACKEND (CONFIG.JS)

File `js/config.js` quan ly dia chi ket noi REST API va WebSocket:
- Khi chay Local qua Nginx Docker Compose: `API_BASE_URL = ""` (dung duong dan tuong doi qua reverse proxy `/api`).
- Khi chay Production tren Render:
  1. Mo file `source/client/js/config.js`.
  2. Gan `API_BASE_URL` bang URL cua Render Web Service (vi du: `https://edunetwork-backend.onrender.com`).
  3. Gan `WS_BASE_URL` bang dia chi WebSocket tuong ung (vi du: `wss://edunetwork-backend.onrender.com/ws`).

## 4. AN TOAN VA BAO MAT PHIA FRONTEND

1. **Khong luu Access Token vao LocalStorage**:
   Access Token duoc luu truc tiep trong bien RAM cua JavaScript (`client.js`). Khi nguoi dung dong trinh duyet hoac tai lai trang, token trong RAM bien mat, frontend tu dong gui yeu cau toi `/api/auth/refresh` de lay token moi qua HttpOnly Cookie. Dieu nay loai bo hoan toan nguy co bi danh cap token qua lo hong XSS doc LocalStorage.
2. **Chong XSS khi hien thi du lieu**:
   Toan bo du lieu do nguoi dung nhap vao (ten, noi dung tin nhan, cau hoi thi, nhan xet) deu duoc chen qua thuoc tinh `textContent` hoac ham `escapeHtml()` truoc khi dua vao DOM.
3. **Phong chong IDOR va phan quyen**:
   Frontend su dung `auth-guard.js` de kiem tra vai tro (Role) truoc khi render cac tinh nang cua Giao vien hay Hoc sinh, tuy nhien quyen thuc su luon duoc kiem tra nghiem ngat o backend.
4. **Co che giam sat phong thi (Proctoring)**:
   - Fullscreen API: Yeu cau bat buoc toan man hinh khi bat dau lam bai.
   - Visibility API & Blur: Phat hien ngay khi hoc sinh chuyen tab, thu nho cua so hoac co ung dung khac de len.
   - Keyboard & Mouse: Chan F12, PrintScreen, Ctrl+C, Ctrl+V, Ctrl+Shift+I, chuot phai.
   - Screen Extended: Phat hien khi ket noi man hinh phu.
   - Debounce: Tranh tinh trang Alt-Tab gay ra nhieu su kien vi pham lien tiep trong 2 giay.

## 5. TRIEN KHAI TREN RENDER STATIC SITE

1. Dang nhap dashboard Render: Nhan **New** > **Static Site**.
2. Chon Repository chua ma nguon du an.
3. Thiet lap thong so:
   - **Root Directory**: `source/client`
   - **Build Command**: De trong (vi day la HTML/CSS/JS thuan khong can build qua webpack hay npm)
   - **Publish Directory**: `.`
4. Nhan **Create Static Site**.
