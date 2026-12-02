import { useState, type ReactNode } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { LayoutGrid, LogOut, X } from "lucide-react";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { useAuthName, useAuthRole } from "@/hooks/useAuth";
import { useAuthStore } from "@/store/useAuthStore";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";
import { BRAND_NAME } from "@/lib/brand";
import { USER_ROLE_LABELS } from "@/features/users/types";
import { BOTTOM_TAB_ITEMS, NAV_GROUPS, isActivePath } from "@/components/layout/navigation";

interface AppShellProps {
  children: ReactNode;
}

function Brand() {
  return <div className="font-semibold">{BRAND_NAME}</div>;
}

export function AppShell({ children }: AppShellProps) {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const name = useAuthName();
  const role = useAuthRole();
  const clearSession = useAuthStore((s) => s.clearSession);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);

  const groups = NAV_GROUPS.map((group) => ({
    ...group,
    items: group.items.filter(
      (item) => !item.roles || (role !== null && item.roles.includes(role)),
    ),
  })).filter((group) => group.items.length > 0);
  const bottomTabs = BOTTOM_TAB_ITEMS.filter(
    (item) => !item.roles || (role !== null && item.roles.includes(role)),
  );
  const onBottomTab = bottomTabs.some((item) => isActivePath(pathname, item.path));

  const handleLogout = () => {
    clearSession();
    navigate(ROUTES.login, { replace: true });
  };

  const initial = name?.slice(0, 1).toUpperCase() ?? "?";

  const navList = (onNavigate?: () => void) => (
    <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-2">
      {groups.map((group) => (
        <div key={group.title ?? "root"} className="space-y-1">
          {group.title && (
            <p className="px-3 pb-1 text-xs font-medium text-muted-foreground">{group.title}</p>
          )}
          {group.items.map((item) => {
            const active = isActivePath(pathname, item.path);
            return (
              <Link
                key={item.path}
                to={item.path}
                onClick={onNavigate}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors md:py-2",
                  active
                    ? "bg-sidebar-accent text-sidebar-accent-foreground"
                    : "text-muted-foreground hover:bg-muted hover:text-foreground",
                )}
              >
                <item.icon className="size-4" aria-hidden />
                {item.label}
              </Link>
            );
          })}
        </div>
      ))}
    </nav>
  );

  const profileFooter = (
    <div className="flex items-center gap-3 border-t p-4">
      <Avatar>
        <AvatarFallback>{initial}</AvatarFallback>
      </Avatar>
      <div className="min-w-0 flex-1">
        <div className="truncate text-sm font-medium">{name}</div>
        {role && <div className="text-xs text-muted-foreground">{USER_ROLE_LABELS[role]}</div>}
      </div>
      <Button variant="ghost" size="icon" onClick={handleLogout} aria-label="로그아웃">
        <LogOut className="size-4" />
      </Button>
    </div>
  );

  return (
    <div className="min-h-svh bg-background">
      <aside className="fixed inset-y-0 left-0 hidden w-60 flex-col border-r bg-sidebar md:flex">
        <div className="px-5 py-4">
          <Brand />
        </div>
        {navList()}
        {profileFooter}
      </aside>

      {mobileNavOpen && (
        <div className="fixed inset-0 z-50 flex md:hidden">
          <div
            className="fixed inset-0 bg-foreground/40"
            onClick={() => setMobileNavOpen(false)}
            aria-hidden
          />
          <div
            role="dialog"
            aria-modal="true"
            aria-label="전체 메뉴"
            className="relative flex w-72 max-w-[85vw] flex-col bg-sidebar pt-[env(safe-area-inset-top)] pb-[env(safe-area-inset-bottom)] shadow-xl"
          >
            <div className="flex items-center justify-between px-5 py-3">
              <Brand />
              <Button
                variant="ghost"
                size="icon"
                onClick={() => setMobileNavOpen(false)}
                aria-label="메뉴 닫기"
              >
                <X className="size-5" />
              </Button>
            </div>
            {navList(() => setMobileNavOpen(false))}
            {profileFooter}
          </div>
        </div>
      )}

      <div className="md:pl-60">
        <header className="sticky top-0 z-40 border-b bg-background/90 pt-[env(safe-area-inset-top)] backdrop-blur">
          <div className="flex h-14 items-center justify-between gap-3 px-4 md:px-6">
            <Link to={ROUTES.home} className="md:hidden" aria-label="홈으로">
              <Brand />
            </Link>
          </div>
        </header>
        <main className="px-4 pt-5 pb-[calc(var(--app-bottom-inset)+1.5rem)] md:px-6 md:pt-6 md:pb-10">
          {/* 메뉴를 옮겨도 콘텐츠 시작점이 흔들리지 않도록 모든 화면이 같은 폭을 쓴다. */}
          <div className="mx-auto w-full max-w-5xl">{children}</div>
        </main>
      </div>

      <nav
        aria-label="주요 메뉴"
        className="fixed inset-x-0 bottom-0 z-40 border-t bg-background/95 pb-[env(safe-area-inset-bottom)] backdrop-blur md:hidden"
      >
        {/* 탭 수가 메뉴 구성에 따라 바뀌므로 칸 수를 계산한다. 마지막 칸은 '전체 메뉴'다. */}
        <div
          className="grid h-16"
          style={{ gridTemplateColumns: `repeat(${bottomTabs.length + 1}, minmax(0, 1fr))` }}
        >
          {bottomTabs.map((item) => {
            const active = isActivePath(pathname, item.path);
            return (
              <Link
                key={item.path}
                to={item.path}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex flex-col items-center justify-center gap-1 text-[11px] font-medium",
                  active ? "text-primary" : "text-muted-foreground",
                )}
              >
                <item.icon className="size-5" aria-hidden />
                {item.label}
              </Link>
            );
          })}
          <button
            type="button"
            onClick={() => setMobileNavOpen(true)}
            className={cn(
              "flex cursor-pointer flex-col items-center justify-center gap-1 text-[11px] font-medium",
              onBottomTab ? "text-muted-foreground" : "text-primary",
            )}
          >
            <LayoutGrid className="size-5" aria-hidden />
            전체 메뉴
          </button>
        </div>
      </nav>
    </div>
  );
}
