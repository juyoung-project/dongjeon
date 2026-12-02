import { cn } from "@/lib/utils";

interface UnderlineTabsProps<T extends string> {
  value: T;
  options: { value: T; label: string }[];
  onChange: (value: T) => void;
  label: string;
}

// 같은 화면 안에서 보기를 바꾸는 탭. 입력값을 고르는 경우에는 SegmentedControl 을 쓴다.
export function UnderlineTabs<T extends string>({
  value,
  options,
  onChange,
  label,
}: UnderlineTabsProps<T>) {
  return (
    // 밑줄은 버튼 안쪽 그림자로 그린다. 음수 여백으로 테두리에 겹치면 가로 스크롤 영역에서 세로 스크롤바가 생긴다.
    <div
      role="tablist"
      aria-label={label}
      className="flex gap-1 overflow-x-auto border-b [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
    >
      {options.map((option) => {
        const selected = option.value === value;
        return (
          <button
            key={option.value}
            type="button"
            role="tab"
            aria-selected={selected}
            onClick={() => onChange(option.value)}
            className={cn(
              "h-11 shrink-0 cursor-pointer px-3 text-sm font-medium whitespace-nowrap transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none",
              selected
                ? "text-foreground shadow-[inset_0_-2px_0_var(--primary)]"
                : "text-muted-foreground hover:text-foreground",
            )}
          >
            {option.label}
          </button>
        );
      })}
    </div>
  );
}
