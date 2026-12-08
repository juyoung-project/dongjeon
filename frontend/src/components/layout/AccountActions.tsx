import { Link, useNavigate } from "react-router-dom";
import { LogOut } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useAuthName, useIsAdmin, useIsAuthenticated } from "@/hooks/useAuth";
import { useAuthStore } from "@/store/useAuthStore";
import { ROUTES } from "@/lib/constants";

const linkClass =
  "flex min-h-11 items-center rounded-full border px-4 text-[15px] font-medium whitespace-nowrap hover:bg-muted";

// 머리글 오른쪽. 사장님 센터는 일반 회원에게도 보인다. 들어가면 가게 등록부터 한다(AppRoutes).
export function AccountActions() {
  const navigate = useNavigate();
  const isAuthenticated = useIsAuthenticated();
  const isAdmin = useIsAdmin();
  const name = useAuthName();
  const clearSession = useAuthStore((s) => s.clearSession);

  if (!isAuthenticated) {
    return (
      <div className="flex items-center gap-2">
        <Link to={ROUTES.owner} className={`${linkClass} hidden sm:flex`}>
          사장님이신가요?
        </Link>
        <Link to={ROUTES.login} className={linkClass}>
          로그인
        </Link>
      </div>
    );
  }

  const logout = () => {
    clearSession();
    navigate(ROUTES.home, { replace: true });
  };

  return (
    <div className="flex items-center gap-2">
      {isAdmin && (
        <Link to={ROUTES.admin} className={`${linkClass} hidden sm:flex`}>
          관리자
        </Link>
      )}
      <Link to={ROUTES.owner} className={linkClass}>
        사장님 센터
      </Link>
      <span className="hidden text-sm font-medium lg:inline">{name}님</span>
      <Button variant="ghost" size="icon" onClick={logout} aria-label="로그아웃">
        <LogOut />
      </Button>
    </div>
  );
}
