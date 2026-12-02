import { Navigate, Outlet } from "react-router-dom";
import { useIsAuthenticated } from "@/hooks/useAuth";
import { ROUTES } from "@/lib/constants";

export function RequireAuth() {
  const isAuthenticated = useIsAuthenticated();

  if (!isAuthenticated) {
    return <Navigate to={ROUTES.login} replace />;
  }

  return <Outlet />;
}
