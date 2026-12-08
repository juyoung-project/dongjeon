import { categoryStyle } from "@/features/leaflets/categoryStyle";
import { cn } from "@/lib/utils";

interface LeafletThumbProps {
  categoryCode: string;
  summary: string;
  className?: string;
}

// 전단 사진 대신 업종 색 바탕에 혜택 한 줄을 크게 보여준다.
export function LeafletThumb({ categoryCode, summary, className }: LeafletThumbProps) {
  return (
    <div
      className={cn(
        "flex shrink-0 items-end overflow-hidden font-bold break-keep text-[#9A3A0A]",
        className,
      )}
      style={{ backgroundColor: categoryStyle(categoryCode).tone }}
    >
      <span className="line-clamp-3 leading-tight">{summary}</span>
    </div>
  );
}
