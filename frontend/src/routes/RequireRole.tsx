import { Navigate, Outlet } from "react-router-dom";
import { useAuthRole } from "@/hooks/useAuth";
import { ROUTES } from "@/lib/constants";
import type { UserRole } from "@/features/users/types";

interface RequireRoleProps {
  roles: UserRole[];
  // 역할이 맞지 않을 때 보낼 곳
  redirectTo?: string;
}

// 화면 진입만 막는다. 실제 권한 검사는 서버가 한다. RequireAuth 안쪽에 둔다.
export function RequireRole({ roles, redirectTo = ROUTES.home }: RequireRoleProps) {
  const role = useAuthRole();

  if (role === null || !roles.includes(role)) {
    return <Navigate to={redirectTo} replace />;
  }

  return <Outlet />;
}
