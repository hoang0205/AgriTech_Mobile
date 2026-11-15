# AgriTech Admin

## Tài liệu AI

Đăng nhập bằng tài khoản quản trị, chọn **Tài liệu AI**, chọn hoặc kéo thả
một tệp `.txt`, `.md`, `.pdf` hoặc `.docx`, rồi nhấn **Nạp tài liệu**.
Trang hiển thị kết quả và tải lại danh sách nguồn tài liệu sau khi nạp thành công.
PDF cần có lớp văn bản; tài liệu chỉ chứa ảnh cần được chuyển thành văn bản trước.

Trong môi trường phát triển, chạy backend ở cổng `2507`, dịch vụ AI ở cổng
`8000` và `npm run dev` cho web. Vite chuyển `/api` đến backend và `/ai-api`
đến `/api` của dịch vụ AI. Web gửi token của phiên quản trị hiện tại;
API AI kiểm tra token và quyền ADMIN qua backend. Không cần sửa backend.
Địa chỉ AI của proxy có thể đổi bằng biến môi trường `AI_PROXY_TARGET`
trước khi chạy Vite (ví dụ `http://localhost:8000`).

Khi triển khai bản build, cấu hình máy chủ web chuyển `/ai-api/*` đến
`http://<AI-host>:8000/api/*`, giữ nguyên header `Authorization` và nội dung
multipart; cho phép thời gian xử lý ít nhất 180 giây. Hoặc đặt
`VITE_AI_BASE_URL=https://<AI-host>/api` lúc build để gọi AI trực tiếp.
Proxy của Vite chỉ áp dụng khi chạy máy chủ phát triển.

Nạp tài liệu bổ sung nội dung vào kho hiện có, không thay thế tài liệu cũ.
API hiện tại không cung cấp xóa tài liệu hay chống nạp trùng; trang không có
các thao tác này. Nếu yêu cầu quá thời gian chờ hoặc mất kết nối, tải lại
danh sách để kiểm tra kết quả trước khi nạp lại.

## React + TypeScript + Vite

This template provides a minimal setup to get React working in Vite with HMR and some ESLint rules.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the ESLint configuration

If you are developing a production application, we recommend updating the configuration to enable type-aware lint rules:

```js
export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      // Other configs...

      // Remove tseslint.configs.recommended and replace with this
      tseslint.configs.recommendedTypeChecked,
      // Alternatively, use this for stricter rules
      tseslint.configs.strictTypeChecked,
      // Optionally, add this for stylistic rules
      tseslint.configs.stylisticTypeChecked,

      // Other configs...
    ],
    languageOptions: {
      parserOptions: {
        project: ['./tsconfig.node.json', './tsconfig.app.json'],
        tsconfigRootDir: import.meta.dirname,
      },
      // other options...
    },
  },
])

```

You can also install [eslint-plugin-react-x](https://npmx.dev/package/eslint-plugin-react-x) and [eslint-plugin-react-dom](https://npmx.dev/package/eslint-plugin-react-dom) for React-specific lint rules:

```js
// eslint.config.js
import reactX from 'eslint-plugin-react-x'
import reactDom from 'eslint-plugin-react-dom'

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      // Other configs...
      // Enable lint rules for React
      reactX.configs['recommended-typescript'],
      // Enable lint rules for React DOM
      reactDom.configs.recommended,
    ],
    languageOptions: {
      parserOptions: {
        project: ['./tsconfig.node.json', './tsconfig.app.json'],
        tsconfigRootDir: import.meta.dirname,
      },
      // other options...
    },
  },
])

```
