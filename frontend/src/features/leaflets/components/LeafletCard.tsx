import { Heart, MapPin } from "lucide-react";
import type { Category, LeafletCardItem } from "@/features/leaflets/types";
import { distanceLabel, walkLabel } from "@/features/leaflets/format";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { DueBadge } from "@/features/leaflets/components/DueBadge";
import { categoryStyle } from "@/features/leaflets/categoryStyle";
import { cn } from "@/lib/utils";

interface LeafletCardProps {
  leaflet: LeafletCardItem;
  category: Category | undefined;
  onToggleSave: (leaflet: LeafletCardItem) => void;
}

function SaveButton({
  leaflet,
  onToggleSave,
  className,
}: LeafletCardProps & { className?: string }) {
  return (
    <button
      type="button"
      onClick={() => onToggleSave(leaflet)}
      aria-label={leaflet.saved ? "저장 취소" : "저장"}
      aria-pressed={leaflet.saved}
      className={cn(
        "flex size-11 cursor-pointer items-center justify-center rounded-full text-point",
        className,
      )}
    >
      <Heart className="size-[22px]" fill={leaflet.saved ? "currentColor" : "none"} aria-hidden />
    </button>
  );
}

// 좁은 화면은 가로 한 줄(앱 시안), 넓은 화면은 세로 카드(웹 시안)로 보인다.
export function LeafletCard(props: LeafletCardProps) {
  const { leaflet, category } = props;

  return (
    <article className="relative flex gap-3.5 rounded-2xl border bg-card p-4 md:flex-col md:gap-0 md:overflow-hidden md:rounded-[18px] md:p-0">
      <LeafletThumb
        categoryCode={leaflet.categoryCode}
        summary={leaflet.summary}
        className="size-[84px] rounded-xl p-2.5 text-[15px] md:hidden"
      />
      <div
        className="hidden h-40 flex-col justify-between p-4 text-[#9A3A0A] md:flex"
        style={{ backgroundColor: categoryStyle(leaflet.categoryCode).tone }}
      >
        <span className="self-start rounded-xl bg-white/80 px-2.5 py-1 text-[13px] font-medium">
          {category?.name}
        </span>
        <span className="text-[28px] leading-tight font-bold break-keep">{leaflet.summary}</span>
      </div>
      <SaveButton
        {...props}
        className="absolute top-2 right-1.5 md:top-2.5 md:right-2.5 md:bg-white"
      />

      <div className="flex min-w-0 flex-1 flex-col gap-1 pr-9 md:gap-1.5 md:px-[22px] md:pt-5 md:pb-6">
        <DueBadge endAt={leaflet.endAt} className="md:hidden" />
        <DueBadge endAt={leaflet.endAt} withDate className="hidden text-sm md:inline" />
        <h3 className="text-base leading-snug font-bold md:text-lg">{leaflet.title}</h3>
        <span className="text-sm text-secondary-foreground md:text-[15px]">
          {leaflet.storeName}
        </span>
        <span className="flex items-center gap-1 text-[13px] text-muted-foreground md:text-sm">
          <MapPin className="size-3.5" aria-hidden />
          {walkLabel(leaflet.distanceM)} · {distanceLabel(leaflet.distanceM)}
        </span>
      </div>
    </article>
  );
}
