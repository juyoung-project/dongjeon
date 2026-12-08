import {
  BookOpen,
  Dumbbell,
  Gift,
  LayoutGrid,
  Scissors,
  ShoppingCart,
  UtensilsCrossed,
  type LucideIcon,
} from "lucide-react";

interface CategoryStyle {
  icon: LucideIcon;
  // 전단 사진이 없을 때 카드 바탕색
  tone: string;
}

// categories.code 별 아이콘과 카드 색. 목록에 없는 새 업종은 기본값을 쓴다.
const STYLES: Record<string, CategoryStyle> = {
  mart: { icon: ShoppingCart, tone: "#FFF3C4" },
  fitness: { icon: Dumbbell, tone: "#FFE3CC" },
  academy: { icon: BookOpen, tone: "#FFEFD6" },
  beauty: { icon: Scissors, tone: "#FFE6DC" },
  food: { icon: UtensilsCrossed, tone: "#FFF7DA" },
  new_open: { icon: Gift, tone: "#FFD9C2" },
};

const DEFAULT_STYLE: CategoryStyle = { icon: LayoutGrid, tone: "#FFF1D1" };

export const ALL_CATEGORIES_ICON = LayoutGrid;

export function categoryStyle(code: string): CategoryStyle {
  return STYLES[code] ?? DEFAULT_STYLE;
}
