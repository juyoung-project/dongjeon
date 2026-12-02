import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Toaster } from "@/components/ui/sonner";
import { AppRoutes } from "@/routes/AppRoutes";
import { SESSION_EXPIRED_EVENT, ROUTES } from "@/lib/constants";

function SessionExpiredListener() {
  const navigate = useNavigate();

  useEffect(() => {
    const handler = () => navigate(ROUTES.login, { replace: true });
    window.addEventListener(SESSION_EXPIRED_EVENT, handler);
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, handler);
  }, [navigate]);

  return null;
}

function App() {
  return (
    <>
      <SessionExpiredListener />
      <AppRoutes />
      {/* 모바일 하단 탭바를 가리지 않도록 그 높이만큼 띄운다(데스크톱은 값이 0). */}
      <Toaster
        offset={{ bottom: "calc(var(--app-bottom-inset) + 24px)" }}
        mobileOffset={{ bottom: "calc(var(--app-bottom-inset) + 16px)" }}
      />
    </>
  );
}

export default App;
