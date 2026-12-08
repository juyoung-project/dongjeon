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
      <Toaster />
    </>
  );
}

export default App;
