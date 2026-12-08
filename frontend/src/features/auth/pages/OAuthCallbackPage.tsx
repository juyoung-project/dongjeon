import { useEffect, useRef } from "react";
import { useNavigate } from "react-router-dom";
import { FullPageSpinner } from "@/components/common/FullPageSpinner";
import { getMe } from "@/features/users/api";
import { useAuthStore } from "@/store/useAuthStore";
import { takeAfterLogin } from "@/lib/afterLogin";
import { ROUTES } from "@/lib/constants";

// 백엔드가 소셜 로그인 뒤 /oauth/callback#token=... 으로 보낸다.
// 토큰이 주소창·방문 기록에 남지 않도록 읽자마자 fragment 를 지운다.
export function OAuthCallbackPage() {
  const navigate = useNavigate();
  const setSession = useAuthStore((s) => s.setSession);
  const clearSession = useAuthStore((s) => s.clearSession);
  // StrictMode 의 이중 실행에서 fragment 가 이미 지워진 두 번째 실행이 실패로 처리되지 않게 한다.
  const handled = useRef(false);

  useEffect(() => {
    if (handled.current) return;
    handled.current = true;

    const token = new URLSearchParams(window.location.hash.slice(1)).get("token");
    window.history.replaceState(null, "", window.location.pathname);

    if (!token) {
      navigate(`${ROUTES.login}?error=oauth`, { replace: true });
      return;
    }

    // 이전 세션이 남아 있으면 api client 가 그 토큰을 실어 보내므로 먼저 비운다.
    clearSession();
    getMe(token)
      .then((me) => {
        setSession({ token, name: me.name, role: me.role });
        navigate(takeAfterLogin(), { replace: true });
      })
      .catch(() => navigate(`${ROUTES.login}?error=oauth`, { replace: true }));
  }, [navigate, setSession, clearSession]);

  return <FullPageSpinner />;
}
