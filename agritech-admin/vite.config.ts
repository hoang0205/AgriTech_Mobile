import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      "/ai-api": {
        target: process.env.AI_PROXY_TARGET || "http://localhost:8000",
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/ai-api/, "/api"),
        timeout: 180000,
        proxyTimeout: 180000,
      },
      "/api": {
        target: "http://localhost:2507",
        changeOrigin: true,
      },
    },
  },
});
