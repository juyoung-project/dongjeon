import { useState } from "react";
import { Heart } from "lucide-react";
import type { Category, LeafletCardItem } from "@/features/leaflets/types";
import { monthDay, walkLabel } from "@/features/leaflets/format";
import { DueSticker } from "@/features/leaflets/components/DueSticker";
import { categoryStyle } from "@/features/leaflets/categoryStyle";
import { Skeleton } from "@/components/ui/skeleton";
import { toFileUrl } from "@/lib/fileUrl";
import { cn } from "@/lib/utils";

interface LeafletCardProps {
  leaflet: LeafletCardItem;
  category: Category | undefined;
  // 없으면 저장 버튼을 그리지 않는다(작성 화면 미리보기).
  onToggleSave?: (leaflet: LeafletCardItem) => void;
  // 카드 본문을 누르면 상세로 간다. 없으면 누를 수 없는 카드가 된다.
  onOpen?: (leaflet: LeafletCardItem) => void;
  // 완성된 사진 주소. 아직 올리지 않은 사진(blob:)처럼 /files 경로가 아닌 것을 보여 줄 때 쓴다.
  coverSrc?: string;
  // 열 수 없는 카드(게시가 끝난 저장 전단). 사진 위에 상태를 덮고 본문을 눌러도 열리지 않는다.
  statusLabel?: string;
  // 가로로 넘기는 줄에서는 폭을 고정한다.
  layout?: "grid" | "rail";
}

const railWidth = "w-[148px] shrink-0 snap-start md:w-[196px]";

// 사진이 먼저 보이는 카드. 사진 아래에 가게, 제목, 혜택, 거리·기간 순으로 글자 크기와 굵기로만 위계를 준다.
export function LeafletCard({
  leaflet,
  category,
  onToggleSave,
  onOpen,
  coverSrc,
  statusLabel,
  layout = "grid",
}: LeafletCardProps) {
  const inactive = statusLabel !== undefined;
  // 파일이 지워졌거나 주소가 틀려 사진을 못 읽으면 깨진 그림 대신 업종 색 면을 보여 준다.
  const [coverFailed, setCoverFailed] = useState(false);
  // 저장할 때만 하트가 튀어 오르게, 누른 뒤에 켠다.
  const [popping, setPopping] = useState(false);
  const coverUrl =
    coverSrc ?? (leaflet.coverImageUrl !== null ? toFileUrl(leaflet.coverImageUrl) : null);
  const showCover = coverUrl !== null && !coverFailed;

  return (
    <article className={cn("group relative flex flex-col gap-2.5", layout === "rail" && railWidth)}>
      <div
        className={cn(
          "relative aspect-[4/5] overflow-hidden rounded-xl bg-muted",
          // 넓은 화면 목록은 네 칸이라 세로로 길면 한 화면에 한 줄도 다 안 들어와 정사각으로 줄인다.
          layout === "grid" && "md:aspect-square",
        )}
      >
        {showCover ? (
          <img
            src={coverUrl}
            alt=""
            loading="lazy"
            onError={() => setCoverFailed(true)}
            className="size-full object-cover"
          />
        ) : (
          <div
            className="flex size-full flex-col justify-between p-3 text-[#8A3408] md:p-4"
            style={{ backgroundColor: categoryStyle(leaflet.categoryCode).tone }}
          >
            <span className="text-[13px] font-medium opacity-80">{category?.name}</span>
            <span
              className={cn(
                // 오른쪽 아래 하트와 겹치지 않게 비워 둔다.
                "line-clamp-4 pr-8 leading-[1.2] font-extrabold tracking-[-0.03em] break-keep",
                layout === "rail" ? "text-lg md:text-xl" : "text-xl md:text-2xl",
              )}
            >
              {leaflet.summary}
            </span>
          </div>
        )}
        {/* 누르는 동안 사진을 살짝 어둡게 해 눌렸다는 것을 보여 준다. */}
        <span className="pointer-events-none absolute inset-0 bg-foreground opacity-0 transition-opacity group-active:opacity-[0.08] md:group-hover:opacity-[0.04]" />
        {!inactive && leaflet.endAt && (
          <DueSticker endAt={leaflet.endAt} className="absolute top-2 left-2" />
        )}
        {inactive && (
          <span className="absolute inset-0 flex items-center justify-center bg-foreground/55 text-[15px] font-bold text-white">
            {statusLabel}
          </span>
        )}
        {onToggleSave && (
          <button
            type="button"
            onClick={() => {
              if (!leaflet.saved) setPopping(true);
              onToggleSave(leaflet);
            }}
            onAnimationEnd={() => setPopping(false)}
            aria-label={leaflet.saved ? "저장 취소" : "저장"}
            aria-pressed={leaflet.saved}
            className="absolute right-1 bottom-1 z-10 flex size-11 cursor-pointer items-center justify-center rounded-full focus-visible:ring-2 focus-visible:ring-white focus-visible:outline-none"
          >
            <Heart
              className={cn(
                "size-6 drop-shadow-[0_1px_2px_rgba(0,0,0,0.35)]",
                leaflet.saved ? "fill-point text-point" : "fill-black/10 text-white",
                popping && "motion-safe:animate-heart-pop",
              )}
              strokeWidth={2}
              aria-hidden
            />
          </button>
        )}
      </div>

      <div className={cn("flex min-w-0 flex-col gap-0.5", inactive && "opacity-60")}>
        <span className="truncate text-[13px] text-muted-foreground">{leaflet.storeName}</span>
        <h3 className="line-clamp-2 text-[15px] leading-snug text-foreground">{leaflet.title}</h3>
        <p className="mt-0.5 line-clamp-1 text-base font-bold tracking-[-0.02em] md:text-[17px]">
          {leaflet.summary}
        </p>
        <p className="mt-1 flex flex-wrap gap-x-2 text-[13px] text-muted-foreground">
          {leaflet.distanceM !== null && <span>{walkLabel(leaflet.distanceM)}</span>}
          {leaflet.endAt && <span>{monthDay(leaflet.endAt)}까지</span>}
        </p>
      </div>

      {/* 카드 전체를 덮는 링크 역할. 저장 버튼은 z-10 으로 위에 둔다. */}
      {!inactive && onOpen && (
        <button
          type="button"
          onClick={() => onOpen(leaflet)}
          aria-label={`${leaflet.title} 자세히 보기`}
          className="absolute inset-0 cursor-pointer rounded-xl focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
        />
      )}
    </article>
  );
}

// 목록을 불러오는 동안 카드 자리를 같은 모양으로 잡아 둔다.
export function LeafletCardSkeleton({ layout = "grid" }: Pick<LeafletCardProps, "layout">) {
  return (
    <div className={cn("flex flex-col gap-2.5", layout === "rail" && railWidth)} aria-hidden>
      <Skeleton
        className={cn("aspect-[4/5] rounded-xl", layout === "grid" && "md:aspect-square")}
      />
      <Skeleton className="h-3.5 w-1/3" />
      <Skeleton className="h-4 w-4/5" />
      <Skeleton className="h-4 w-1/2" />
    </div>
  );
}
