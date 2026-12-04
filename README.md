# AgriTech Mobile & Admin Web

Repository chứa giao diện phía client của hệ thống mua bán nông sản **AgriTech**, gồm 2 phần:
- `Mobile/`: Ứng dụng Android cho người mua và người bán (Kotlin + Jetpack Compose).
- `agritech-admin/`: Trang web quản trị cho Admin (React + TypeScript + Vite + Ant Design).

Các repo liên quan:
- Backend API: https://github.com/hoang0205/AgriTech
- AI Service: https://github.com/hoang0205/AgriTech_AI

## Công nghệ sử dụng

**Android App (`Mobile/`)**
- Kotlin, Jetpack Compose (Material 3), Navigation Compose
- Hilt (Dependency Injection), Retrofit + OkHttp, Coil
- Firebase (Auth, Firestore cho chat realtime, Cloud Messaging)
- Google Maps SDK & Location Services

**Admin Web (`agritech-admin/`)**
- React 19, TypeScript, Vite
- Ant Design 6, React Router 7, Axios

## Cấu trúc thư mục

```text
AgriTech_Mobile/
├── Mobile/                  # Project Android (Gradle)
│   └── app/src/main/java/com/example/agritech_mobile/
│       ├── data/            # Models, Retrofit API, Repositories
│       ├── di/              # Cấu hình Hilt & NetworkModule (BASE_URL)
│       ├── service/         # Firebase Messaging Service
│       └── ui/              # Các màn hình Compose (mua/bán, giỏ hàng, đơn hàng, chat, AI...)
├── agritech-admin/          # Web quản trị (React + Vite)
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   └── api.ts
│   └── vite.config.ts       # Proxy /api -> :2507, /ai-api -> :8000
└── README.md
```

## Hướng dẫn cài đặt và sử dụng

> Cần chạy trước **Backend API** (mặc định cổng `2507`) và **AI Service** (mặc định cổng `8000`) để dùng đầy đủ tính năng.

### 1. Chạy ứng dụng Android (`Mobile/`)

**Yêu cầu:** Android Studio (bản hỗ trợ AGP/Kotlin mới), JDK 11+, thiết bị Android (API 24+) hoặc Emulator.

1. Mở thư mục `Mobile/` bằng Android Studio và đợi Gradle sync xong.
2. Thêm Google Maps API Key vào file `Mobile/local.properties`:
   ```properties
   MAPS_API_KEY=YOUR_GOOGLE_MAPS_API_KEY
   ```
3. Kiểm tra địa chỉ server trong `Mobile/app/src/main/java/com/example/agritech_mobile/di/NetworkModule.kt`:
   - Nếu chạy trên **Android Emulator** cùng máy với backend: đổi `SERVER_IP` thành `"10.0.2.2"`.
   - Nếu chạy trên **điện thoại thật** cùng mạng Wi-Fi: đổi `SERVER_IP` thành IP LAN của máy chạy backend (ví dụ `"192.168.1.x"`) và khai báo thêm IP đó trong `Mobile/app/src/main/res/xml/network_security_config.xml`.
4. Kiểm tra file `Mobile/app/google-services.json` khớp với Firebase project của bạn (nếu tự dựng Firebase riêng).
5. Bấm **Run** trên Android Studio hoặc build từ terminal:
   ```bash
   cd Mobile
   .\gradlew.bat assembleDebug
   ```

### 2. Chạy trang Admin Web (`agritech-admin/`)

**Yêu cầu:** Node.js 18+.

1. Cài đặt dependencies:
   ```bash
   cd agritech-admin
   npm install
   ```
2. Chạy dev server:
   ```bash
   npm run dev
   ```
3. Truy cập `http://localhost:5173`.
   - Vite đã cấu hình sẵn proxy trong `vite.config.ts`:
     - `/api` → `http://localhost:2507` (Backend)
     - `/ai-api` → `http://localhost:8000` (AI Service)
   - Nếu cần build bản production:
     ```bash
     npm run build
     ```
