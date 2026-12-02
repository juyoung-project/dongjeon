import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

// 0이 아닌 경고 수치만 숫자 색으로 강조해 평소에는 눈에 띄지 않게 한다.
export type SummaryTone = "default" | "warning" | "danger";

export interface SummaryItem {
  label: string;
  value: ReactNode;
  hint?: ReactNode;
  tone?: SummaryTone;
}

const VALUE_TONE: Record<SummaryTone, string> = {
  default: "text-foreground",
  warning: "text-warning",
  danger: "text-destructive",
};

// 여러 수치를 카드 여러 장 대신 한 덩어리로 보여준다. 칸 사이 구분선은 gap-px 사이로 비치는 테두리색이다.
export function SummaryStrip({ items }: { items: SummaryItem[] }) {
  return (
    <dl
      className={cn(
        "grid grid-cols-2 gap-px overflow-hidden rounded-lg border bg-border",
        items.length === 3 ? "sm:grid-cols-3" : items.length >= 4 && "sm:grid-cols-4",
      )}
    >
      {items.map((item, index) => (
        <div
          key={item.label}
          className={cn(
            "bg-card px-4 py-3",
            // 휴대폰 2열에서 항목이 홀수면 마지막 칸을 넓혀 빈 회색 칸이 보이지 않게 한다.
            items.length % 2 === 1 && index === items.length - 1 && "col-span-2 sm:col-span-1",
          )}
        >
          <dt className="text-xs text-muted-foreground">{item.label}</dt>
          <dd
            className={cn(
              "mt-1 text-lg font-semibold break-keep tabular-nums sm:text-xl",
              VALUE_TONE[item.tone ?? "default"],
            )}
          >
            {item.value}
          </dd>
          {item.hint && <dd className="text-xs text-muted-foreground">{item.hint}</dd>}
        </div>
      ))}
    </dl>
  );
}
