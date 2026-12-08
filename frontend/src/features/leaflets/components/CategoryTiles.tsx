import type { Category } from "@/features/leaflets/types";
import { ALL_CATEGORIES_ICON, categoryStyle } from "@/features/leaflets/categoryStyle";
import { cn } from "@/lib/utils";

interface CategoryTilesProps {
  categories: Category[];
  // null 이면 전체
  value: string | null;
  onChange: (code: string | null) => void;
}

function Tile({
  label,
  icon: Icon,
  active,
  onClick,
}: {
  label: string;
  icon: typeof ALL_CATEGORIES_ICON;
  active: boolean;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn(
        "flex h-[76px] cursor-pointer flex-col items-center justify-center gap-1 rounded-2xl border-[1.5px] text-[13px] md:h-[88px] md:text-[15px]",
        active ? "border-[#FFB020] bg-brand-tint font-bold" : "border-border bg-card font-medium",
      )}
    >
      <Icon className="size-6 text-point md:size-[26px]" strokeWidth={1.8} aria-hidden />
      {label}
    </button>
  );
}

export function CategoryTiles({ categories, value, onChange }: CategoryTilesProps) {
  return (
    <nav
      aria-label="업종"
      className="grid grid-cols-4 gap-2 md:grid-cols-[repeat(auto-fill,minmax(110px,1fr))] md:gap-2.5"
    >
      <Tile
        label="전체"
        icon={ALL_CATEGORIES_ICON}
        active={value === null}
        onClick={() => onChange(null)}
      />
      {categories.map((category) => (
        <Tile
          key={category.code}
          label={category.name}
          icon={categoryStyle(category.code).icon}
          active={value === category.code}
          onClick={() => onChange(category.code)}
        />
      ))}
    </nav>
  );
}
