interface CategoryStyle {
  // 전단 사진이 없을 때 카드 바탕색
  tone: string;
}

// categories.code 별 카드 색. 목록에 없는 새 업종은 기본값을 쓴다.
const STYLES: Record<string, CategoryStyle> = {
  mart: { tone: "#FFF3C4" },
  fitness: { tone: "#FFE3CC" },
  academy: { tone: "#FFEFD6" },
  beauty: { tone: "#FFE6DC" },
  food: { tone: "#FFF7DA" },
  new_open: { tone: "#FFD9C2" },
};

const DEFAULT_STYLE: CategoryStyle = { tone: "#FFF1D1" };

export function categoryStyle(code: string): CategoryStyle {
  return STYLES[code] ?? DEFAULT_STYLE;
}
