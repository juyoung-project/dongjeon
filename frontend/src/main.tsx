import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import "./index.css";
import App from "./App.tsx";

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    {/* zustand 세션 갱신과 라우터 이동이 같은 렌더에 반영되게 한다. 아니면 로그인·로그아웃 직후 PublicRoute·RequireAuth 의 이동이 앞선 이동을 덮는다. */}
    <BrowserRouter useTransitions={false}>
      <App />
    </BrowserRouter>
  </StrictMode>,
);
