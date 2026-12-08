import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { BrandLogo } from "@/components/brand/BrandLogo";
import { AccountActions } from "@/components/layout/AccountActions";
import { ROUTES } from "@/lib/constants";

interface UserLayoutProps {
  // 넓은 화면 머리글 가운데(검색창 등)
  headerCenter?: ReactNode;
  children: ReactNode;
}

// 이웃(일반 사용자) 화면. 넓은 화면은 웹 시안, 좁은 화면은 앱 시안 배치를 따른다.
export function UserLayout({ headerCenter, children }: UserLayoutProps) {
  return (
    <div className="min-h-svh bg-background">
      <header className="border-b pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex max-w-[1200px] items-center gap-4 px-5 py-3 md:px-6 md:py-3.5">
          <Link to={ROUTES.home} aria-label="홈으로">
            <BrandLogo />
          </Link>
          <div className="hidden flex-1 md:block">{headerCenter}</div>
          <div className="ml-auto md:ml-0">
            <AccountActions />
          </div>
        </div>
      </header>
      <main className="mx-auto flex max-w-[1200px] flex-col gap-5 px-5 pt-5 pb-16 md:gap-9 md:px-8 md:pt-12 md:pb-26">
        {children}
      </main>
    </div>
  );
}
