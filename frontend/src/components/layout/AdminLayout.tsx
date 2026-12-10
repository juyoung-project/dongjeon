import type { ReactNode } from "react";
import { Link, NavLink } from "react-router-dom";
import { BrandLogo } from "@/components/brand/BrandLogo";
import { AccountActions } from "@/components/layout/AccountActions";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

interface AdminLayoutProps {
  // 승인 대기 건수. 메뉴 옆 숫자로 보인다.
  pendingCount?: number;
  children: ReactNode;
}

// 관리자 화면. 넓은 화면은 왼쪽 메뉴, 좁은 화면은 위쪽 메뉴다.
export function AdminLayout({ pendingCount, children }: AdminLayoutProps) {
  return (
    <div className="flex min-h-svh flex-col bg-background md:flex-row">
      <nav className="flex flex-wrap items-center gap-1 border-b px-3.5 py-3 md:w-60 md:shrink-0 md:flex-col md:flex-nowrap md:items-stretch md:border-r md:border-b-0 md:py-5">
        <div className="flex items-center gap-2.5 px-2 md:pb-4">
          <Link to={ROUTES.home} aria-label="홈으로">
            <BrandLogo />
          </Link>
          {/* 좁은 화면은 메뉴와 계정 버튼을 한 줄에 두려고 숨긴다. 역할은 계정 메뉴에 보인다. */}
          <span className="hidden border-l pl-2.5 font-medium text-muted-foreground sm:inline">
            관리자
          </span>
        </div>
        <NavLink
          to={ROUTES.adminReviews}
          className={({ isActive }) =>
            cn(
              "flex min-h-11 items-center justify-between gap-2 rounded-[10px] px-3",
              isActive
                ? "bg-muted font-bold text-foreground"
                : "text-muted-foreground hover:bg-muted hover:text-foreground",
            )
          }
        >
          전단 승인
          {pendingCount !== undefined && pendingCount > 0 && (
            <span className="flex h-6 min-w-6 items-center justify-center rounded-full bg-point px-1.5 text-[13px] text-white">
              {pendingCount}
            </span>
          )}
        </NavLink>
        <NavLink
          to={ROUTES.adminStores}
          className={({ isActive }) =>
            cn(
              "flex min-h-11 items-center justify-between gap-2 rounded-[10px] px-3",
              isActive
                ? "bg-muted font-bold text-foreground"
                : "text-muted-foreground hover:bg-muted hover:text-foreground",
            )
          }
        >
          업체 관리
        </NavLink>
        <div className="ml-auto md:mt-auto md:ml-0 md:pt-4">
          <AccountActions variant="sidebar" />
        </div>
      </nav>
      <main className="flex min-w-0 flex-1 flex-col gap-5 px-5 pt-6 pb-16 md:px-11 md:pt-11 md:pb-18">
        {children}
      </main>
    </div>
  );
}
