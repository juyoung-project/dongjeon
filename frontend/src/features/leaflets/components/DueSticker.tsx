import { daysLeft, isDueSoon } from "@/features/leaflets/format";
import { cn } from "@/lib/utils";

interface DueStickerProps {
  endAt: string;
  className?: string;
}

// 마감이 가까운 전단에만 붙는 노란 스티커. 종이 전단의 세일 스티커처럼 살짝 기울여 사진 위에 붙인다.
export function DueSticker({ endAt, className }: DueStickerProps) {
  if (!isDueSoon(endAt)) return null;
  const days = daysLeft(endAt);
  if (days < 0) return null;
  const label = days === 0 ? ["오늘", "마감"] : days === 1 ? ["내일", "마감"] : [`D-${days}`];
  return (
    <span
      className={cn(
        "pointer-events-none flex size-[54px] -rotate-[8deg] flex-col items-center justify-center rounded-full bg-brand text-[13px] leading-[1.15] font-extrabold tracking-[-0.03em] text-foreground shadow-[0_2px_6px_rgba(31,29,26,0.18)] ring-2 ring-white",
        className,
      )}
    >
      {label.map((line) => (
        <span key={line}>{line}</span>
      ))}
    </span>
  );
}
