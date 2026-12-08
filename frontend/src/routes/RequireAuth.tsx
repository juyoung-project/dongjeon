import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useIsAuthenticated } from "@/hooks/useAuth";
import { rememberAfterLogin } from "@/lib/afterLogin";
import { ROUTES } from "@/lib/constants";

export function RequireAuth() {
  const isAuthenticated = useIsAuthenticated();
  const location = useLocation();

  if (!isAuthenticated) {
    rememberAfterLogin(location.pathname + location.search);
    return <Navigate to={ROUTES.login} replace />;
  }

  return <Outlet />;
}
