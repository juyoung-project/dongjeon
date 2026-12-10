import type { ReactNode } from "react";
import { Link, NavLink } from "react-router-dom";
import { BrandLogo } from "@/components/brand/BrandLogo";
import { AccountActions } from "@/components/layout/AccountActions";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

interface OwnerLayoutProps {
  // 머리글 오른쪽에 보일 가게 이름
  storeName?: string;
  // 가게가 정지된 상태면 머리글 아래에 안내를 보인다.
  suspended?: boolean;
  children: ReactNode;
}

const NAV = [
  { label: "내 전단", path: ROUTES.owner },
  { label: "가게 정보", path: ROUTES.ownerStore },
];

// 사장님 센터. 메뉴는 밑줄 탭으로, 넓은 화면은 머리글 안에, 좁은 화면은 머리글 아래 줄에 둔다.
export function OwnerLayout({ storeName, suspended, children }: OwnerLayoutProps) {
  const navLinks = (className: string) =>
    NAV.map((item) => (
      <NavLink
        key={item.path}
        to={item.path}
        end
        className={({ isActive }) =>
          cn(
            "flex shrink-0 items-center text-[15px] whitespace-nowrap transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none",
            isActive
              ? "font-bold text-foreground shadow-[inset_0_-2px_0_var(--foreground)]"
              : "font-medium text-muted-foreground hover:text-foreground",
            className,
          )
        }
      >
        {item.label}
      </NavLink>
    ));

  return (
    <div className="min-h-svh bg-background">
      <header className="border-b pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex max-w-[1200px] items-center gap-6 px-5 md:h-16 md:px-6">
          <Link to={ROUTES.owner} className="flex shrink-0 items-center gap-2.5 py-3 md:py-0">
            <BrandLogo />
            <span className="border-l pl-2.5 font-medium whitespace-nowrap text-muted-foreground">
              사장님 센터
            </span>
          </Link>
          <nav aria-label="사장님 센터 메뉴" className="hidden gap-6 self-stretch md:flex">
            {navLinks("")}
          </nav>
          <div className="ml-auto flex items-center gap-3">
            {storeName && <span className="hidden text-sm font-medium md:inline">{storeName}</span>}
            <AccountActions />
          </div>
        </div>
        <nav
          aria-label="사장님 센터 메뉴"
          className="flex gap-6 overflow-x-auto px-5 [scrollbar-width:none] md:hidden [&::-webkit-scrollbar]:hidden"
        >
          {navLinks("h-11")}
        </nav>
      </header>
      {suspended && (
        <div role="alert" className="border-b bg-destructive/10 text-sm text-destructive">
          <p className="mx-auto max-w-[1200px] px-5 py-3 md:px-8">
            이용이 정지된 가게예요. 지금은 전단이 이웃에게 보이지 않아요. 고객센터로 문의해 주세요.
          </p>
        </div>
      )}
      <main className="mx-auto flex max-w-[1200px] flex-col gap-6 px-5 pt-6 pb-16 md:gap-9 md:px-8 md:pt-12 md:pb-26">
        {children}
      </main>
    </div>
  );
}
