import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { cn } from "@/lib/utils";

interface LeafletRailProps {
  title: string;
  description?: string;
  children: ReactNode;
}

const arrowClass =
  "flex size-9 cursor-pointer items-center justify-center rounded-full border bg-background hover:bg-muted disabled:cursor-default disabled:opacity-30 disabled:hover:bg-background";

// 가로로 넘기는 전단 줄. 좁은 화면에서는 화면 끝까지 붙여 다음 카드가 살짝 보이게 해 넘길 수 있다는 것을 알린다.
// 넓은 화면은 마우스로 옆으로 넘기기 어려워 제목 옆 화살표로 한 화면씩 옮긴다.
export function LeafletRail({ title, description, children }: LeafletRailProps) {
  const trackRef = useRef<HTMLDivElement>(null);
  const [edges, setEdges] = useState({ start: true, end: true });

  const measure = useCallback(() => {
    const track = trackRef.current;
    if (!track) return;
    // 소수점 픽셀 때문에 끝까지 가도 1px 남는 경우가 있어 여유를 둔다.
    setEdges({
      start: track.scrollLeft <= 1,
      end: track.scrollLeft + track.clientWidth >= track.scrollWidth - 1,
    });
  }, []);

  useEffect(() => {
    const track = trackRef.current;
    if (!track) return;
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(track);
    return () => observer.disconnect();
  }, [measure]);

  const move = (direction: 1 | -1) => {
    const track = trackRef.current;
    if (track) track.scrollBy({ left: direction * track.clientWidth * 0.9, behavior: "smooth" });
  };

  return (
    <section className="flex flex-col gap-3.5" aria-label={title}>
      <div className="flex items-end justify-between gap-3">
        <div className="flex flex-col gap-0.5">
          <h2 className="text-lg font-bold tracking-[-0.02em] md:text-xl">{title}</h2>
          {description && <p className="text-sm text-muted-foreground">{description}</p>}
        </div>
        <div className={cn("hidden gap-1.5", !(edges.start && edges.end) && "md:flex")}>
          <button
            type="button"
            onClick={() => move(-1)}
            disabled={edges.start}
            aria-label={`${title} 이전`}
            className={arrowClass}
          >
            <ChevronLeft className="size-[18px]" aria-hidden />
          </button>
          <button
            type="button"
            onClick={() => move(1)}
            disabled={edges.end}
            aria-label={`${title} 다음`}
            className={arrowClass}
          >
            <ChevronRight className="size-[18px]" aria-hidden />
          </button>
        </div>
      </div>
      <div
        ref={trackRef}
        onScroll={measure}
        className="-mx-5 flex snap-x snap-mandatory scroll-px-5 gap-3 overflow-x-auto px-5 pb-1 [scrollbar-width:none] md:mx-0 md:scroll-px-0 md:gap-5 md:px-0 [&::-webkit-scrollbar]:hidden"
      >
        {children}
      </div>
    </section>
  );
}
