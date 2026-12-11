import { useEffect, useState, type ReactNode } from "react";
import { Link, NavLink } from "react-router-dom";
import { BrandLogo } from "@/components/brand/BrandLogo";
import { AccountActions } from "@/components/layout/AccountActions";
import { getIssueQueue, getReviewQueue, getStoreSuggestionList } from "@/features/admin/api";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

interface AdminLayoutProps {
  // 승인 대기 건수. 메뉴 옆 숫자로 보인다.
  pendingCount?: number;
  // 처리할 신고가 있는 전단 수
  issueCount?: number;
  // 받음 상태 가게 추천 묶음 수
  suggestionCount?: number;
  children: ReactNode;
}

interface MenuCounts {
  pending?: number;
  issue?: number;
  suggestion?: number;
}

// 화면이 넘기지 않은 숫자만 불러온다. 넘긴 숫자는 아직 불러오는 중(undefined)이어도 화면 값을 기다린다.
// 배지용이라 불러오지 못하면 숫자를 생략한다.
function useMenuCounts(props: AdminLayoutProps): MenuCounts {
  const [loaded, setLoaded] = useState<MenuCounts>({});
  const needPending = !("pendingCount" in props);
  const needIssue = !("issueCount" in props);
  const needSuggestion = !("suggestionCount" in props);

  useEffect(() => {
    let ignore = false;
    const set = (patch: MenuCounts) => {
      if (!ignore) setLoaded((prev) => ({ ...prev, ...patch }));
    };
    if (needPending) {
      getReviewQueue()
        .then((items) => set({ pending: items.length }))
        .catch(() => undefined);
    }
    if (needIssue) {
      getIssueQueue()
        .then((items) => set({ issue: items.length }))
        .catch(() => undefined);
    }
    if (needSuggestion) {
      getStoreSuggestionList("RECEIVED")
        .then((groups) => set({ suggestion: groups.reduce((sum, g) => sum + g.stores.length, 0) }))
        .catch(() => undefined);
    }
    return () => {
      ignore = true;
    };
  }, [needPending, needIssue, needSuggestion]);

  return {
    pending: needPending ? loaded.pending : props.pendingCount,
    issue: needIssue ? loaded.issue : props.issueCount,
    suggestion: needSuggestion ? loaded.suggestion : props.suggestionCount,
  };
}

const navClass = ({ isActive }: { isActive: boolean }) =>
  cn(
    "flex min-h-11 items-center justify-between gap-2 rounded-[10px] px-3",
    isActive
      ? "bg-muted font-bold text-foreground"
      : "text-muted-foreground hover:bg-muted hover:text-foreground",
  );

function CountBadge({ count }: { count: number | undefined }) {
  if (count === undefined || count === 0) return null;
  return (
    <span className="flex h-6 min-w-6 items-center justify-center rounded-full bg-point px-1.5 text-[13px] text-white">
      {count}
    </span>
  );
}

// 관리자 화면. 넓은 화면은 왼쪽 메뉴, 좁은 화면은 위쪽 메뉴다.
// 숫자 prop 을 넘긴 화면은 그 값을 쓰고, 넘기지 않은 메뉴의 숫자는 레이아웃이 불러온다.
export function AdminLayout(props: AdminLayoutProps) {
  const { children } = props;
  const counts = useMenuCounts(props);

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
        <NavLink to={ROUTES.admin} end className={navClass}>
          대시보드
        </NavLink>
        <NavLink to={ROUTES.adminReviews} className={navClass}>
          전단 승인
          <CountBadge count={counts.pending} />
        </NavLink>
        <NavLink to={ROUTES.adminIssues} className={navClass}>
          신고
          <CountBadge count={counts.issue} />
        </NavLink>
        <NavLink to={ROUTES.adminSuggestions} className={navClass}>
          가게 추천
          <CountBadge count={counts.suggestion} />
        </NavLink>
        <NavLink to={ROUTES.adminStores} className={navClass}>
          업체 관리
        </NavLink>
        <NavLink to={ROUTES.adminRegions} className={navClass}>
          지역 설정
        </NavLink>
        <NavLink to={ROUTES.adminCategories} className={navClass}>
          업종 설정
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
