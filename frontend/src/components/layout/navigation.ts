import { Home, type LucideIcon } from "lucide-react";
import { ROUTES } from "@/lib/constants";
import type { UserRole } from "@/features/users/types";

export interface NavItem {
  label: string;
  path: string;
  icon: LucideIcon;
  // 지정하면 이 역할에게만 보인다. 실제 차단은 서버가 같은 기준으로 한다.
  roles?: UserRole[];
}

export interface NavGroup {
  title: string | null;
  items: NavItem[];
}

export const NAV_ITEMS = {
  home: { label: "홈", path: ROUTES.home, icon: Home },
} satisfies Record<string, NavItem>;

export const NAV_GROUPS: NavGroup[] = [{ title: null, items: [NAV_ITEMS.home] }];

// 모바일 하단 탭. 가장 자주 여는 화면만 두고 나머지는 '전체 메뉴'로 연다.
export const BOTTOM_TAB_ITEMS: NavItem[] = [NAV_ITEMS.home];

export function isActivePath(pathname: string, path: string) {
  return pathname === path || pathname.startsWith(`${path}/`);
}
