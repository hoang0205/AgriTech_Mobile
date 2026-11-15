import React from "react";
import ReactDOM from "react-dom/client";
import { ConfigProvider } from "antd";
import viVN from "antd/locale/vi_VN";
import "antd/dist/reset.css";
import "./index.css";
import App from "./App";
import AuthGate from "./AuthGate";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <ConfigProvider
      locale={viVN}
      theme={{
        token: {
          colorPrimary: "#1B6E2A",
          colorSuccess: "#1B6E2A",
          colorText: "#1F2D21",
          colorTextSecondary: "#647266",
          colorBgLayout: "#F4F7F4",
          colorBorder: "#E3EAE2",
          colorBorderSecondary: "#EDF2EC",
          borderRadius: 12,
          borderRadiusLG: 16,
          controlHeight: 40,
          fontFamily: '"Be Vietnam Pro", "Segoe UI", Arial, sans-serif',
        },
        components: {
          Button: {
            primaryShadow: "0 4px 12px rgba(27, 110, 42, 0.22)",
            fontWeight: 500,
          },
          Card: {
            borderRadiusLG: 16,
          },
          Table: {
            headerBg: "#F3F7F2",
            headerColor: "#2C422E",
            rowHoverBg: "#F7FAF6",
            borderColor: "#EBF0EA",
          },
          Menu: {
            itemBg: "transparent",
            itemSelectedBg: "#E8F4E6",
            itemSelectedColor: "#1B6E2A",
            itemHoverBg: "#F2F6F1",
            itemBorderRadius: 12,
            itemHeight: 46,
            iconSize: 18,
          },
        },
      }}
    >
      <AuthGate>
        {({ session, onLogout, loggingOut }) => (
          <App
            userName={session.fullName}
            onLogout={onLogout}
            loggingOut={loggingOut}
          />
        )}
      </AuthGate>
    </ConfigProvider>
  </React.StrictMode>,
);
