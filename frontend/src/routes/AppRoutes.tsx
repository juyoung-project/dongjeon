import { Navigate, Route, Routes } from "react-router-dom";
import { PublicRoute } from "@/routes/PublicRoute";
import { RequireAuth } from "@/routes/RequireAuth";
import { LoginPage } from "@/features/auth/pages/LoginPage";
import { SignupPage } from "@/features/auth/pages/SignupPage";
import { OAuthCallbackPage } from "@/features/auth/pages/OAuthCallbackPage";
import { HomePage } from "@/features/home/pages/HomePage";
import { ROUTES } from "@/lib/constants";

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<PublicRoute />}>
        <Route path={ROUTES.login} element={<LoginPage />} />
        <Route path={ROUTES.signup} element={<SignupPage />} />
      </Route>

      {/* 로그인 여부와 관계없이 열린다. 백엔드가 소셜 로그인 결과를 이 주소로 돌려보낸다. */}
      <Route path={ROUTES.oauthCallback} element={<OAuthCallbackPage />} />

      <Route element={<RequireAuth />}>
        <Route path={ROUTES.home} element={<HomePage />} />
      </Route>

      <Route path="/" element={<Navigate to={ROUTES.login} replace />} />
      <Route path="*" element={<Navigate to={ROUTES.login} replace />} />
    </Routes>
  );
}
