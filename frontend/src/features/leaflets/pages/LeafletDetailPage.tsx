import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { Heart, Link2, MapPin, Navigation, Phone, Share2 } from "lucide-react";
import { toast } from "sonner";
import { UserLayout } from "@/components/layout/UserLayout";
import { EmptyState } from "@/components/common/EmptyState";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { Skeleton } from "@/components/ui/skeleton";
import { DueSticker } from "@/features/leaflets/components/DueSticker";
import { LeafletCard } from "@/features/leaflets/components/LeafletCard";
import { IssueReportDialog } from "@/features/leaflets/components/IssueReportDialog";
import { categoryStyle } from "@/features/leaflets/categoryStyle";
import {
  getCategoryList,
  getEndedLeaflet,
  getLeaflet,
  recordLeafletEvent,
  saveLeaflet,
  unsaveLeaflet,
} from "@/features/leaflets/api";
import { daysLeft, dueLabel, periodLabel } from "@/features/leaflets/format";
import { kakaoDirectionsUrl, kakaoMapUrl } from "@/features/leaflets/kakaoMap";
import { shareLeaflet } from "@/features/leaflets/share";
import type {
  Category,
  EndedLeaflet,
  LeafletDetail,
  LeafletDetailLocationState,
  LeafletEventSource,
  LeafletEventType,
} from "@/features/leaflets/types";
import { DEFAULT_REGION, regionLabel } from "@/features/region/regions";
import { useRegionStore } from "@/features/region/useRegionStore";
import { isApiError } from "@/api/errors";
import { useIsAuthenticated } from "@/hooks/useAuth";
import { ROUTES, leafletDetailPath } from "@/lib/constants";
import { toFileUrl } from "@/lib/fileUrl";
import { cn } from "@/lib/utils";

const actionClass =
  "flex min-h-14 flex-1 cursor-pointer items-center justify-center gap-2 rounded-xl px-5 text-base font-bold";

// 사진을 옆으로 넘겨 본다. 넓은 화면은 아래 작은 사진을 눌러 바로 옮겨 간다.
function Gallery({
  title,
  summary,
  categoryCode,
  images,
  endAt,
}: {
  title: string;
  summary: string;
  categoryCode: string;
  images: string[];
  endAt: string;
}) {
  const [index, setIndex] = useState(0);
  const [failed, setFailed] = useState<Set<string>>(new Set());
  const trackRef = useRef<HTMLDivElement>(null);
  const shown = images.filter((url) => !failed.has(url));

  const goTo = (next: number) => {
    const track = trackRef.current;
    if (track) track.scrollTo({ left: track.clientWidth * next, behavior: "smooth" });
  };

  return (
    <section className="flex flex-col gap-3" aria-label="전단 사진">
      {/* 좁은 화면은 사진을 머리글 바로 아래부터 화면 폭 가득 채운다. */}
      <div className="relative -mx-5 -mt-5 md:mx-0 md:mt-0">
        <div
          ref={trackRef}
          onScroll={(e) =>
            setIndex(Math.round(e.currentTarget.scrollLeft / e.currentTarget.clientWidth))
          }
          className="flex aspect-[4/5] snap-x snap-mandatory overflow-x-auto bg-muted [scrollbar-width:none] md:rounded-2xl [&::-webkit-scrollbar]:hidden"
        >
          {shown.length > 0 ? (
            shown.map((url, i) => (
              <img
                key={url}
                src={toFileUrl(url)}
                alt={`${title} 사진 ${i + 1}`}
                onError={() => setFailed((prev) => new Set(prev).add(url))}
                className="size-full shrink-0 snap-center object-contain"
              />
            ))
          ) : (
            <div
              className="flex size-full items-end p-7 text-[34px] leading-[1.15] font-extrabold tracking-[-0.03em] break-keep text-[#8A3408] md:p-10 md:text-[44px]"
              style={{ backgroundColor: categoryStyle(categoryCode).tone }}
            >
              {summary}
            </div>
          )}
        </div>
        <DueSticker endAt={endAt} className="absolute top-4 left-4 size-16 text-[15px]" />
        {shown.length > 1 && (
          <span className="absolute right-4 bottom-4 rounded-full bg-foreground/60 px-2.5 py-1 text-[13px] font-medium text-white tabular-nums">
            {index + 1} / {shown.length}
          </span>
        )}
      </div>
      {shown.length > 1 && (
        <ul className="hidden gap-2 md:flex">
          {shown.map((url, i) => (
            <li key={url}>
              <button
                type="button"
                onClick={() => goTo(i)}
                aria-label={`사진 ${i + 1} 보기`}
                aria-pressed={i === index}
                className={cn(
                  "block cursor-pointer overflow-hidden rounded-lg ring-2 ring-offset-2 transition-opacity",
                  i === index ? "ring-foreground" : "ring-transparent opacity-60 hover:opacity-100",
                )}
              >
                <img src={toFileUrl(url)} alt="" className="size-16 object-cover" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function DetailSkeleton() {
  return (
    <UserLayout>
      <div
        className="grid gap-6 md:grid-cols-[minmax(0,1.05fr)_minmax(0,1fr)] md:gap-14"
        aria-hidden
      >
        <Skeleton className="-mx-5 -mt-5 aspect-[4/5] rounded-none md:mx-0 md:mt-0 md:rounded-2xl" />
        <div className="flex flex-col gap-3">
          <Skeleton className="h-4 w-1/3" />
          <Skeleton className="h-8 w-4/5" />
          <Skeleton className="h-7 w-1/2" />
          <Skeleton className="h-4 w-2/5" />
        </div>
      </div>
    </UserLayout>
  );
}

// 같은 라우트에서 id 만 바뀌면 인스턴스가 재사용되므로 key 로 상태와 VIEW 기록을 전단마다 새로 시작한다.
export function LeafletDetailPage() {
  const leafletId = Number(useParams().leafletId);
  return <LeafletDetailView key={leafletId} leafletId={leafletId} />;
}

function LeafletDetailView({ leafletId }: { leafletId: number }) {
  const location = useLocation();
  const navigate = useNavigate();
  const isAuthenticated = useIsAuthenticated();
  // 주소로 바로 열면 state 가 없다.
  const entry = location.state as LeafletDetailLocationState | null;
  const fromShare = new URLSearchParams(location.search).get("from") === "share";
  const source: LeafletEventSource | null = entry?.source ?? (fromShare ? "SHARE_LINK" : null);

  const [leaflet, setLeaflet] = useState<LeafletDetail | null>(null);
  const [notFound, setNotFound] = useState(!Number.isInteger(leafletId) || leafletId <= 0);
  const [error, setError] = useState<string | null>(null);
  const [popping, setPopping] = useState(false);
  const [issueOpen, setIssueOpen] = useState(false);
  const viewRecorded = useRef(false);
  const saving = useRef(false);

  // 열 때마다 한 번만 기록한다. StrictMode 의 이중 실행과 재요청에도 중복으로 보내지 않는다.
  useEffect(() => {
    if (notFound) return;
    let ignore = false;
    getLeaflet(leafletId, null)
      .then((row) => {
        if (ignore) return;
        setLeaflet(row);
        if (!viewRecorded.current) {
          viewRecorded.current = true;
          void recordLeafletEvent({
            leafletId: row.id,
            eventType: "VIEW",
            source,
            distanceM: row.distanceM ?? entry?.distanceM ?? null,
          });
        }
      })
      .catch((e: unknown) => {
        if (ignore) return;
        if (isApiError(e) && e.status === 404) setNotFound(true);
        else setError("전단을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.");
      });
    return () => {
      ignore = true;
    };
  }, [leafletId, notFound, entry, source]);

  if (notFound) {
    return <EndedLeafletView leafletId={leafletId} />;
  }
  if (error) {
    return (
      <UserLayout>
        <ErrorAlert message={error} />
      </UserLayout>
    );
  }
  if (!leaflet) return <DetailSkeleton />;

  const distanceM = leaflet.distanceM ?? entry?.distanceM ?? null;
  const images = leaflet.imageUrls;
  const hasCoordinates = leaflet.latitude !== null && leaflet.longitude !== null;
  const hasLink = leaflet.linkUrl !== null && /^https?:\/\//i.test(leaflet.linkUrl);
  const days = daysLeft(leaflet.endAt);

  // 기록은 기다리지 않고 바로 연다.
  const record = (eventType: LeafletEventType) =>
    void recordLeafletEvent({
      leafletId: leaflet.id,
      eventType,
      source,
      distanceM,
    });

  // 지도 보기는 대응하는 이벤트 종류가 없어 기록하지 않는다.
  const openExternal = (eventType: LeafletEventType | null, url: string) => {
    if (eventType) record(eventType);
    window.open(url, "_blank", "noopener,noreferrer");
  };
  const openDirections = () =>
    openExternal(
      "DIRECTIONS",
      kakaoDirectionsUrl(leaflet.storeName, leaflet.latitude!, leaflet.longitude!),
    );

  // 요청이 끝나기 전에는 다시 누르지 못하게 해 저장·취소 요청이 엇갈리지 않게 한다.
  const share = async () => {
    if (await shareLeaflet(leaflet.id, leaflet.title)) record("SHARE");
  };

  const toggleSave = async () => {
    if (!isAuthenticated) {
      toast("저장하려면 로그인해 주세요.");
      navigate(ROUTES.login);
      return;
    }
    if (saving.current) return;
    saving.current = true;
    const saved = !leaflet.saved;
    if (saved) setPopping(true);
    const delta = saved ? 1 : -1;
    const patch = (value: boolean, change: number) =>
      setLeaflet((row) =>
        row ? { ...row, saved: value, saveCount: Math.max(0, row.saveCount + change) } : row,
      );
    patch(saved, delta);
    try {
      await (saved ? saveLeaflet(leaflet.id) : unsaveLeaflet(leaflet.id));
    } catch (e) {
      if (saved && isApiError(e) && e.status === 404) {
        toast("게시가 끝난 전단이에요");
        setNotFound(true);
        return;
      }
      patch(!saved, -delta);
      toast("저장을 처리하지 못했어요. 잠시 뒤 다시 해 주세요.");
    } finally {
      saving.current = false;
    }
  };

  const heart = (
    <Heart
      className={cn(
        "size-6",
        leaflet.saved ? "fill-point text-point" : "text-foreground",
        popping && "motion-safe:animate-heart-pop",
      )}
      onAnimationEnd={() => setPopping(false)}
      aria-hidden
    />
  );
  const saveButton = (className: string) => (
    <button
      type="button"
      onClick={() => void toggleSave()}
      aria-label={leaflet.saved ? "저장 취소" : "저장"}
      aria-pressed={leaflet.saved}
      className={cn(
        "flex shrink-0 cursor-pointer flex-col items-center justify-center rounded-xl text-[11px] font-medium text-muted-foreground",
        className,
      )}
    >
      {heart}
      {leaflet.saveCount > 0 ? leaflet.saveCount : "저장"}
    </button>
  );
  const shareButton = (className: string) => (
    <button
      type="button"
      onClick={() => void share()}
      aria-label="공유"
      className={cn(
        "flex shrink-0 cursor-pointer flex-col items-center justify-center rounded-xl text-[11px] font-medium text-muted-foreground",
        className,
      )}
    >
      <Share2 className="size-6 text-foreground" aria-hidden />
      공유
    </button>
  );
  const callButton = leaflet.storePhone && (
    <a
      href={`tel:${leaflet.storePhone}`}
      onClick={() => record("CALL")}
      className={cn(actionClass, "border bg-background hover:bg-muted")}
    >
      <Phone className="size-[18px]" aria-hidden />
      전화하기
    </a>
  );
  const directionsButton = hasCoordinates && (
    <button
      type="button"
      onClick={openDirections}
      className={cn(actionClass, "bg-brand text-foreground hover:bg-brand/85")}
    >
      <Navigation className="size-[18px]" aria-hidden />
      길찾기
    </button>
  );

  return (
    <UserLayout>
      <div className="grid gap-6 pb-24 md:grid-cols-[minmax(0,1.05fr)_minmax(0,1fr)] md:gap-14 md:pb-0">
        <Gallery
          title={leaflet.title}
          summary={leaflet.summary}
          categoryCode={leaflet.categoryCode}
          images={images}
          endAt={leaflet.endAt}
        />

        <div className="flex min-w-0 flex-col md:sticky md:top-8 md:self-start">
          <p className="flex gap-2 text-sm text-muted-foreground">
            <span>{leaflet.categoryName}</span>
            <span aria-hidden className="text-input">
              |
            </span>
            <span>{leaflet.storeName}</span>
          </p>
          <h1 className="mt-1.5 text-[22px] leading-snug font-bold tracking-[-0.02em] break-keep md:text-[28px]">
            {leaflet.title}
          </h1>
          <p className="mt-3 text-[22px] font-extrabold tracking-[-0.03em] break-keep md:text-[26px]">
            {leaflet.summary}
          </p>
          <p className="mt-3 flex flex-wrap items-center gap-x-2.5 text-[15px]">
            <span className={cn("font-bold", days <= 3 ? "text-point-strong" : "text-foreground")}>
              {dueLabel(leaflet.endAt)}
            </span>
            <span className="text-muted-foreground">
              {periodLabel(leaflet.startAt, leaflet.endAt)}
            </span>
          </p>

          <div className="mt-6 hidden gap-2 md:flex">
            {saveButton("size-14 border hover:bg-muted")}
            {shareButton("size-14 border hover:bg-muted")}
            {callButton}
            {directionsButton}
          </div>

          {leaflet.description && (
            <section className="mt-8 border-t pt-6" aria-label="혜택 안내">
              <h2 className="text-base font-bold">혜택 안내</h2>
              <p className="mt-2.5 text-[15px] leading-[1.75] whitespace-pre-line text-secondary-foreground">
                {leaflet.description}
              </p>
            </section>
          )}

          <section className="mt-8 border-t pt-6" aria-label="가게 정보">
            <h2 className="text-base font-bold">가게 정보</h2>
            <dl className="mt-3 grid grid-cols-[4.5rem_1fr] gap-x-3 gap-y-2.5 text-[15px]">
              <dt className="text-muted-foreground">가게</dt>
              <dd className="font-medium">{leaflet.storeName}</dd>
              <dt className="text-muted-foreground">주소</dt>
              <dd className="flex flex-col items-start gap-1">
                {leaflet.storeAddress}
                {hasCoordinates && (
                  <button
                    type="button"
                    onClick={() =>
                      openExternal(
                        null,
                        kakaoMapUrl(leaflet.storeName, leaflet.latitude!, leaflet.longitude!),
                      )
                    }
                    className="flex min-h-9 cursor-pointer items-center gap-1 text-sm font-medium text-secondary-foreground underline underline-offset-4"
                  >
                    <MapPin className="size-4" aria-hidden />
                    지도에서 보기
                  </button>
                )}
              </dd>
              {leaflet.businessHours && (
                <>
                  <dt className="text-muted-foreground">영업시간</dt>
                  <dd className="whitespace-pre-line">{leaflet.businessHours}</dd>
                </>
              )}
              {leaflet.storePhone && (
                <>
                  <dt className="text-muted-foreground">전화</dt>
                  <dd>{leaflet.storePhone}</dd>
                </>
              )}
            </dl>
            {hasLink && (
              <button
                type="button"
                onClick={() => openExternal("URL_CLICK", leaflet.linkUrl as string)}
                className="mt-4 flex min-h-11 cursor-pointer items-center gap-1.5 text-[15px] font-medium underline underline-offset-4"
              >
                <Link2 className="size-4" aria-hidden />
                가게가 올린 링크 열기
              </button>
            )}
          </section>
          <button
            type="button"
            onClick={() => setIssueOpen(true)}
            className="mt-6 min-h-11 cursor-pointer self-start text-sm text-muted-foreground underline underline-offset-4"
          >
            잘못된 정보 알리기
          </button>
          <IssueReportDialog leafletId={leaflet.id} open={issueOpen} onOpenChange={setIssueOpen} />
        </div>
      </div>

      {/* 좁은 화면은 저장·전화·길찾기를 화면 아래에 붙여 어디까지 내려 읽어도 바로 누를 수 있게 한다. */}
      <div className="fixed inset-x-0 bottom-0 z-30 flex gap-2 border-t bg-background px-4 pt-2.5 pb-[max(0.75rem,env(safe-area-inset-bottom))] md:hidden">
        {saveButton("w-14")}
        {shareButton("w-14")}
        {callButton}
        {directionsButton}
      </div>
    </UserLayout>
  );
}

// 처음 기본 동네 그대로면 동네를 고른 적이 없는 것으로 본다.
function useHasChosenRegion(): boolean {
  return useRegionStore(
    (state) => state.regions.length !== 1 || state.regions[0].code !== DEFAULT_REGION.code,
  );
}

// 상세가 404 일 때. 기간이 끝난 전단이면 같은 가게의 게시 중 전단과 가게 동네로 이어 주고, 그 밖은 일반 안내만 둔다.
function EndedLeafletView({ leafletId }: { leafletId: number }) {
  const navigate = useNavigate();
  const setRegions = useRegionStore((state) => state.setRegions);
  const hasChosenRegion = useHasChosenRegion();
  // undefined: 확인 중, null: 마감 전단이 아님
  const validId = Number.isInteger(leafletId) && leafletId > 0;
  const [ended, setEnded] = useState<EndedLeaflet | null | undefined>(validId ? undefined : null);
  const [categories, setCategories] = useState<Category[]>([]);

  useEffect(() => {
    if (!validId) return;
    let ignore = false;
    getEndedLeaflet(leafletId)
      .then((data) => {
        if (ignore) return;
        setEnded(data);
        // 사진 없는 카드의 업종 이름용이라 불러오지 못하면 이름 없이 둔다.
        if (data.storeLeaflets.length > 0) {
          getCategoryList()
            .then((rows) => {
              if (!ignore) setCategories(rows);
            })
            .catch(() => undefined);
        }
      })
      .catch(() => {
        if (!ignore) setEnded(null);
      });
    return () => {
      ignore = true;
    };
  }, [leafletId, validId]);

  if (ended === undefined) return <DetailSkeleton />;
  if (ended === null) {
    return (
      <UserLayout>
        <EmptyState
          title="게시가 끝났거나 없는 전단이에요"
          action={
            <Link to={ROUTES.home} className="font-bold text-primary underline">
              홈으로 가기
            </Link>
          }
        />
      </UserLayout>
    );
  }

  const region = ended.region;
  const openRegion = () => {
    if (!region) return;
    setRegions([region]);
    navigate(ROUTES.home);
  };

  return (
    <UserLayout>
      <div className="flex flex-col gap-6">
        <div className="flex flex-col gap-1">
          <span className="text-sm text-muted-foreground">마감된 전단</span>
          <h1 className="text-[22px] font-bold break-keep md:text-[26px]">{ended.storeName}</h1>
        </div>

        {ended.storeLeaflets.length > 0 ? (
          <section className="flex flex-col gap-3">
            <h2 className="text-[17px] font-bold">이 가게의 다른 전단</h2>
            <div className="grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 md:gap-x-5">
              {ended.storeLeaflets.map((card) => (
                <LeafletCard
                  key={card.id}
                  leaflet={card}
                  category={categories.find((category) => category.code === card.categoryCode)}
                  onOpen={(item) => navigate(leafletDetailPath(item.id))}
                />
              ))}
            </div>
          </section>
        ) : (
          <p className="text-[15px] text-muted-foreground">이 가게에 게시 중인 전단이 없습니다.</p>
        )}

        <div className="flex flex-wrap gap-2">
          {region && !hasChosenRegion && (
            <button
              type="button"
              onClick={openRegion}
              className="min-h-11 cursor-pointer rounded-full bg-brand px-5 text-[15px] font-bold text-foreground hover:bg-brand/85"
            >
              {regionLabel(region)} 전단 보기
            </button>
          )}
          <Link
            to={ROUTES.home}
            className="flex min-h-11 items-center rounded-full border px-5 text-[15px] font-medium hover:bg-muted"
          >
            홈으로 가기
          </Link>
        </div>
      </div>
    </UserLayout>
  );
}
