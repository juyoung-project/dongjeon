import type { Category } from "@/features/leaflets/types";
import { cn } from "@/lib/utils";

interface CategoryTabsProps {
  categories: Category[];
  // null 이면 전체
  value: string | null;
  onChange: (code: string | null) => void;
  className?: string;
}

// 업종 고르기. 아이콘 상자 대신 글자 탭으로 두고, 좁은 화면에서는 가로로 넘긴다.
export function CategoryTabs({ categories, value, onChange, className }: CategoryTabsProps) {
  const options = [{ code: null, name: "전체" }, ...categories];
  return (
    <nav
      aria-label="업종"
      className={cn(
        "flex gap-5 overflow-x-auto border-b [scrollbar-width:none] md:gap-7 [&::-webkit-scrollbar]:hidden",
        className,
      )}
    >
      {options.map((option) => {
        const active = option.code === value;
        return (
          <button
            key={option.code ?? "all"}
            type="button"
            onClick={() => onChange(option.code)}
            aria-pressed={active}
            className={cn(
              "h-12 shrink-0 cursor-pointer text-base whitespace-nowrap transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none md:text-[17px]",
              active
                ? "font-bold text-foreground shadow-[inset_0_-2px_0_var(--foreground)]"
                : "font-medium text-muted-foreground hover:text-foreground",
            )}
          >
            {option.name}
          </button>
        );
      })}
    </nav>
  );
}
