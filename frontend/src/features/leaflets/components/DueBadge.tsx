import { dueLabel, isDueSoon, monthDay } from "@/features/leaflets/format";
import { cn } from "@/lib/utils";

interface DueBadgeProps {
  endAt: string;
  // 넓은 화면에서는 끝나는 날짜도 함께 보여준다.
  withDate?: boolean;
  className?: string;
}

export function DueBadge({ endAt, withDate = false, className }: DueBadgeProps) {
  return (
    <span
      className={cn(
        "self-start rounded-md px-2 py-0.5 text-[13px] font-bold",
        isDueSoon(endAt) ? "bg-point-soft text-point-strong" : "bg-muted text-secondary-foreground",
        className,
      )}
    >
      {dueLabel(endAt)}
      {withDate && ` · ${monthDay(endAt)}까지`}
    </span>
  );
}
