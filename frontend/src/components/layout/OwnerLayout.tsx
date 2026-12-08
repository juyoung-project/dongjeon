import type { ReactNode } from "react";
import { Link, NavLink } from "react-router-dom";
import { BrandLogo } from "@/components/brand/BrandLogo";
import { AccountActions } from "@/components/layout/AccountActions";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

interface OwnerLayoutProps {
  // 머리글 오른쪽에 보일 가게 이름
  storeName?: string;
  children: ReactNode;
}

const NAV = [
  { label: "내 전단", path: ROUTES.owner },
  { label: "가게 정보", path: ROUTES.ownerStore },
];

// 사장님 센터
export function OwnerLayout({ storeName, children }: OwnerLayoutProps) {
  return (
    <div className="min-h-svh bg-background">
      <header className="border-b pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex max-w-[1200px] flex-wrap items-center gap-x-5 gap-y-2 px-5 py-3 md:px-6">
          <Link to={ROUTES.owner} className="flex items-center gap-2.5">
            <BrandLogo />
            <span className="border-l pl-2.5 font-medium text-muted-foreground">사장님 센터</span>
          </Link>
          <nav className="flex gap-1">
            {NAV.map((item) => (
              <NavLink
                key={item.path}
                to={item.path}
                end
                className={({ isActive }) =>
                  cn(
                    "flex min-h-11 items-center rounded-[10px] px-3.5 text-[15px]",
                    isActive
                      ? "bg-brand-soft font-bold"
                      : "text-secondary-foreground hover:bg-muted",
                  )
                }
              >
                {item.label}
              </NavLink>
            ))}
          </nav>
          <div className="ml-auto flex items-center gap-3">
            {storeName && <span className="hidden text-sm font-medium md:inline">{storeName}</span>}
            <AccountActions />
          </div>
        </div>
      </header>
      <main className="mx-auto flex max-w-[1200px] flex-col gap-6 px-5 pt-6 pb-16 md:gap-9 md:px-8 md:pt-12 md:pb-26">
        {children}
      </main>
    </div>
  );
}
