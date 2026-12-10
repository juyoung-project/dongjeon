import { Link, useNavigate } from "react-router-dom";
import {
  ChevronDown,
  ChevronsUpDown,
  Heart,
  House,
  LogOut,
  ShieldCheck,
  Store,
  UserRound,
} from "lucide-react";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { useAuthName, useAuthRole, useIsAdmin, useIsAuthenticated } from "@/hooks/useAuth";
import { useAuthStore } from "@/store/useAuthStore";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

const linkClass =
  "flex min-h-11 items-center rounded-full border px-4 text-[15px] font-medium whitespace-nowrap hover:bg-muted";

const itemClass = "min-h-11 gap-2.5 rounded-lg px-3 text-[15px]";

const ROLE_LABELS = { USER: "회원", MERCHANT: "사장님", ADMIN: "관리자" } as const;

interface AccountActionsProps {
  // header: 머리글 오른쪽. sidebar: 관리자 화면 왼쪽 메뉴 맨 아래(좁은 화면에서는 위쪽 메뉴 오른쪽).
  variant?: "header" | "sidebar";
}

// 자주 쓰는 저장한 전단만 밖에 두고, 나머지 이동과 로그아웃은 이름을 누르면 열리는 메뉴에 둔다.
// 사장님 센터는 일반 회원에게도 보인다. 들어가면 가게 등록부터 한다(AppRoutes).
export function AccountActions({ variant = "header" }: AccountActionsProps) {
  const navigate = useNavigate();
  const isAuthenticated = useIsAuthenticated();
  const isAdmin = useIsAdmin();
  const name = useAuthName() ?? "회원";
  const role = useAuthRole();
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

  const roleLabel = role ? ROLE_LABELS[role] : ROLE_LABELS.USER;
  // 프로필 사진 기능이 없어 이름 첫 글자 대신 사람 모양 아이콘으로 계정 자리를 표시한다.
  const accountIcon = (
    <span
      className="flex size-9 shrink-0 items-center justify-center rounded-full bg-muted text-secondary-foreground"
      aria-hidden
    >
      <UserRound className="size-5" strokeWidth={2} />
    </span>
  );
  const logoutItem = (
    <DropdownMenuItem variant="destructive" onSelect={logout} className={itemClass}>
      <LogOut />
      로그아웃
    </DropdownMenuItem>
  );

  if (variant === "sidebar") {
    return (
      <DropdownMenu>
        <DropdownMenuTrigger
          aria-label={`${name} 계정 메뉴`}
          className="flex min-h-11 cursor-pointer items-center gap-2.5 rounded-xl text-left outline-none hover:bg-muted focus-visible:ring-2 focus-visible:ring-ring md:w-full md:border md:p-2.5"
        >
          {accountIcon}
          <span className="hidden min-w-0 flex-1 flex-col md:flex">
            <span className="truncate text-[15px] font-bold">{name}</span>
            <span className="text-[13px] text-muted-foreground">{roleLabel}</span>
          </span>
          <ChevronsUpDown className="hidden size-4 text-muted-foreground md:block" aria-hidden />
        </DropdownMenuTrigger>
        <DropdownMenuContent
          side="top"
          align="end"
          className="w-56 p-1.5 md:w-(--radix-dropdown-menu-trigger-width)"
        >
          <DropdownMenuLabel className="flex flex-col px-3 py-2 md:hidden">
            <span className="truncate text-[15px] font-bold text-foreground">{name}</span>
            <span className="text-[13px] font-normal">{roleLabel}</span>
          </DropdownMenuLabel>
          <DropdownMenuSeparator className="md:hidden" />
          <DropdownMenuItem asChild className={itemClass}>
            <Link to={ROUTES.home}>
              <House />
              서비스 화면 보기
            </Link>
          </DropdownMenuItem>
          <DropdownMenuSeparator />
          {logoutItem}
        </DropdownMenuContent>
      </DropdownMenu>
    );
  }

  return (
    <div className="flex items-center gap-1.5">
      <Link
        to={ROUTES.saved}
        aria-label="저장한 전단"
        className={cn(linkClass, "gap-1.5 px-3 sm:px-4")}
      >
        <Heart className="size-[18px]" aria-hidden />
        <span className="hidden sm:inline">저장한 전단</span>
      </Link>
      <DropdownMenu>
        <DropdownMenuTrigger
          aria-label={`${name} 계정 메뉴`}
          className="flex min-h-11 cursor-pointer items-center gap-1.5 rounded-full border px-3 outline-none hover:bg-muted focus-visible:ring-2 focus-visible:ring-ring data-[state=open]:bg-muted sm:px-4"
        >
          <UserRound className="size-[18px]" aria-hidden />
          <span className="hidden max-w-28 truncate text-[15px] font-medium sm:inline">{name}</span>
          <ChevronDown className="hidden size-4 text-muted-foreground sm:block" aria-hidden />
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" sideOffset={6} className="w-56 p-1.5">
          <DropdownMenuLabel className="flex flex-col px-3 py-2">
            <span className="truncate text-[15px] font-bold text-foreground">{name}</span>
            <span className="text-[13px] font-normal">{roleLabel}</span>
          </DropdownMenuLabel>
          <DropdownMenuSeparator />
          <DropdownMenuItem asChild className={itemClass}>
            <Link to={ROUTES.owner}>
              <Store />
              사장님 센터
            </Link>
          </DropdownMenuItem>
          {isAdmin && (
            <DropdownMenuItem asChild className={itemClass}>
              <Link to={ROUTES.admin}>
                <ShieldCheck />
                관리자 화면
              </Link>
            </DropdownMenuItem>
          )}
          <DropdownMenuSeparator />
          {logoutItem}
        </DropdownMenuContent>
      </DropdownMenu>
    </div>
  );
}
