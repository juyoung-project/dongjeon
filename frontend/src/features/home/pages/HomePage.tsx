import { useEffect, useRef, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ChevronDown, ChevronRight, Search } from "lucide-react";
import { toast } from "sonner";
import { UserLayout } from "@/components/layout/UserLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { CategoryTabs } from "@/features/leaflets/components/CategoryTabs";
import { LeafletCard, LeafletCardSkeleton } from "@/features/leaflets/components/LeafletCard";
import { LeafletRail } from "@/features/leaflets/components/LeafletRail";
import { daysLeft, daysSince } from "@/features/leaflets/format";
import {
  getCategoryList,
  getLeafletList,
  saveLeaflet,
  unsaveLeaflet,
} from "@/features/leaflets/api";
import type {
  Category,
  LeafletCardItem,
  LeafletDetailLocationState,
  LeafletSort,
} from "@/features/leaflets/types";
import { useCurrentPosition } from "@/features/leaflets/useCurrentPosition";
import { isApiError } from "@/api/errors";
import { getOpenRegionList } from "@/features/region/api";
import { RegionPicker } from "@/features/region/components/RegionPicker";
import { StoreSuggestionForm } from "@/features/suggestion/components/StoreSuggestionForm";
import { useCurrentRegion, useRegionStore } from "@/features/region/useRegionStore";
import { regionLabel } from "@/features/region/regions";
import { useIsAuthenticated, useIsMerchant } from "@/hooks/useAuth";
import { ROUTES, leafletDetailPath } from "@/lib/constants";
import { cn } from "@/lib/utils";
import { LeafletMap } from "@/features/leaflets/components/LeafletMap";
import { KAKAO_JS_KEY } from "@/features/leaflets/kakaoMapSdk";

const SORTS: { value: LeafletSort; label: string }[] = [
  { value: "DUE", label: "마감 임박순" },
  { value: "NEAR", label: "가까운순" },
];

const VIEWS: { value: "list" | "map"; label: string }[] = [
  { value: "list", label: "목록" },
  { value: "map", label: "지도" },
];

// 키 입력마다 요청하지 않도록 입력이 멈춘 뒤에 검색어를 반영한다.
const KEYWORD_DEBOUNCE_MS = 300;
// 서버가 30자를 넘는 검색어를 400 으로 거절한다.
const KEYWORD_MAX_LENGTH = 30;
// 주제별 줄: 마감 임박 강조 기준(기획서 7.1: 3일 이하)과 같은 날 수를 쓴다.
const DUE_SOON_DAYS = 3;
const FRESH_DAYS = 3;
const RAIL_MAX_ITEMS = 10;
// 줄 하나에 카드가 이보다 적으면 넘길 거리가 없어 숨긴다.
const RAIL_MIN_ITEMS = 2;
// 전체 전단이 이보다 적으면 줄과 목록에 같은 카드가 겹쳐 보여 줄을 숨긴다.
const RAIL_MIN_TOTAL = 6;

function SearchBox({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  return (
    <label className="flex h-[50px] items-center gap-2.5 rounded-[14px] bg-muted px-4 md:h-12 md:rounded-full">
      <Search className="size-5 text-muted-foreground" aria-hidden />
      <span className="sr-only">혜택 검색</span>
      <input
        type="search"
        maxLength={KEYWORD_MAX_LENGTH}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder="찾는 게 있나요? 예: 필라테스 체험, 계란 특가"
        className="min-w-0 flex-1 bg-transparent text-base outline-none"
      />
    </label>
  );
}

export function HomePage() {
  const navigate = useNavigate();
  const isAuthenticated = useIsAuthenticated();
  const isMerchant = useIsMerchant();
  const region = useCurrentRegion();
  const regions = useRegionStore((s) => s.regions);
  const selectRegion = useRegionStore((s) => s.select);

  const [categories, setCategories] = useState<Category[]>([]);
  // 오픈 동네 코드. 빈 화면 문구에만 쓰므로 불러오지 못하면 null 로 두고 일반 문구를 보인다.
  const [openCodes, setOpenCodes] = useState<Set<string> | null>(null);
  const [leaflets, setLeaflets] = useState<LeafletCardItem[] | null>(null);
  const [categoryCode, setCategoryCode] = useState<string | null>(null);
  const [sort, setSort] = useState<LeafletSort>("DUE");
  const [view, setView] = useState<"list" | "map">("list");
  const [keyword, setKeyword] = useState("");
  const [debouncedKeyword, setDebouncedKeyword] = useState("");
  const { position, request: requestPosition } = useCurrentPosition();
  const [regionOpen, setRegionOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getCategoryList()
      .then(setCategories)
      .catch(() => setError("업종을 불러오지 못했어요."));
    getOpenRegionList()
      .then((rows) => setOpenCodes(new Set(rows.map((row) => row.code))))
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedKeyword(keyword), KEYWORD_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [keyword]);

  // 조건이 바뀌면 이전 요청을 취소해 늦게 도착한 응답이 화면을 덮지 못하게 한다.
  useEffect(() => {
    const controller = new AbortController();
    getLeafletList(
      { regionCode: region.code, categoryCode, keyword: debouncedKeyword, sort, position },
      controller.signal,
    )
      .then((rows) => {
        if (controller.signal.aborted) return;
        setLeaflets(rows);
        setError(null);
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setError("혜택을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.");
        }
      });
    return () => controller.abort();
  }, [region.code, categoryCode, debouncedKeyword, sort, position]);

  const sortSeq = useRef(0);
  // 위치 확인을 기다리는 동안 다른 정렬을 눌렀다면 늦게 온 결과는 버린다.
  const changeSort = async (next: LeafletSort) => {
    const seq = ++sortSeq.current;
    if (next === "NEAR") {
      const found = await requestPosition();
      if (seq !== sortSeq.current) return;
      if (found === null) {
        toast("위치를 쓸 수 없어 마감 임박순으로 보여 드려요");
        setSort("DUE");
        return;
      }
    }
    setSort(next);
  };

  const patchSaved = (leafletId: number, saved: boolean) =>
    setLeaflets(
      (rows) => rows?.map((row) => (row.id === leafletId ? { ...row, saved } : row)) ?? rows,
    );

  // 보기는 로그인 없이 되지만 저장은 로그인이 필요하다(기획서 7.1). 먼저 바꾸고 실패하면 되돌린다.
  const savingIds = useRef(new Set<number>());
  // 같은 전단의 요청이 끝나기 전에는 다시 누르지 못하게 해 저장·취소 요청이 엇갈리지 않게 한다.
  const toggleSave = async (leaflet: LeafletCardItem) => {
    if (!isAuthenticated) {
      toast("저장하려면 로그인해 주세요.");
      navigate(ROUTES.login);
      return;
    }
    if (savingIds.current.has(leaflet.id)) return;
    savingIds.current.add(leaflet.id);
    const saved = !leaflet.saved;
    patchSaved(leaflet.id, saved);
    try {
      await (saved ? saveLeaflet(leaflet.id) : unsaveLeaflet(leaflet.id));
    } catch (e) {
      if (saved && isApiError(e) && e.status === 404) {
        toast("게시가 끝난 전단이에요");
        setLeaflets((rows) => rows?.filter((row) => row.id !== leaflet.id) ?? rows);
        return;
      }
      patchSaved(leaflet.id, !saved);
      toast("저장을 처리하지 못했어요. 잠시 뒤 다시 해 주세요.");
    } finally {
      savingIds.current.delete(leaflet.id);
    }
  };

  const openLeaflet = (leaflet: LeafletCardItem) => {
    const source = debouncedKeyword.trim() ? "SEARCH" : categoryCode ? "CATEGORY" : "HOME";
    const state: LeafletDetailLocationState = { source, distanceM: leaflet.distanceM };
    navigate(leafletDetailPath(leaflet.id), { state });
  };

  const categoryByCode = new Map(categories.map((category) => [category.code, category]));
  const selectedCategory = categoryCode ? categoryByCode.get(categoryCode) : undefined;

  // 전체를 둘러볼 때만 주제별 줄을 보여 준다. 전단이 적으면 같은 카드가 줄과 목록에 겹쳐 보이므로 숨긴다.
  const browsing = categoryCode === null && !debouncedKeyword.trim();
  const showRails =
    view === "list" && browsing && leaflets !== null && leaflets.length >= RAIL_MIN_TOTAL;
  const dueSoon = (leaflets ?? [])
    .filter((row) => daysLeft(row.endAt) >= 0 && daysLeft(row.endAt) <= DUE_SOON_DAYS)
    .sort((a, b) => a.endAt.localeCompare(b.endAt))
    .slice(0, RAIL_MAX_ITEMS);
  const fresh = (leaflets ?? [])
    .filter((row) => daysSince(row.startAt) <= FRESH_DAYS)
    .sort((a, b) => b.startAt.localeCompare(a.startAt))
    .slice(0, RAIL_MAX_ITEMS);

  const card = (leaflet: LeafletCardItem, layout: "grid" | "rail") => (
    <LeafletCard
      key={leaflet.id}
      leaflet={leaflet}
      category={categoryByCode.get(leaflet.categoryCode)}
      onToggleSave={toggleSave}
      onOpen={openLeaflet}
      layout={layout}
    />
  );

  return (
    <UserLayout headerCenter={<SearchBox value={keyword} onChange={setKeyword} />}>
      <section className="flex flex-col gap-4">
        <div className="flex flex-col gap-1">
          <h1>
            <button
              type="button"
              onClick={() => setRegionOpen((open) => !open)}
              aria-expanded={regionOpen}
              aria-label={`${regionLabel(region)}, 동네 바꾸기`}
              className="-ml-1 flex cursor-pointer items-center gap-1 rounded-lg px-1 text-[26px] leading-tight font-extrabold tracking-[-0.03em] hover:bg-muted md:text-[32px]"
            >
              {region.dong}
              <ChevronDown
                className={cn("size-6 transition-transform md:size-7", regionOpen && "rotate-180")}
                strokeWidth={2.4}
                aria-hidden
              />
            </button>
          </h1>
          <p className="text-[15px] text-muted-foreground md:text-base">
            {region.sigungu ?? region.sido} 이웃 가게 혜택{" "}
            {leaflets === null ? "" : `${leaflets.length}개`}
          </p>
          {regions.length > 1 && (
            <div className="mt-2 flex flex-wrap gap-2">
              {regions.map((r, index) => (
                <button
                  key={r.code}
                  type="button"
                  onClick={() => selectRegion(index)}
                  aria-pressed={r.code === region.code}
                  className={cn(
                    "min-h-9 cursor-pointer rounded-full border px-3.5 text-sm",
                    r.code === region.code
                      ? "border-brand bg-brand-soft font-bold text-foreground"
                      : "font-medium hover:bg-muted",
                  )}
                >
                  {r.dong}
                </button>
              ))}
            </div>
          )}
        </div>
        <div className="md:hidden">
          <SearchBox value={keyword} onChange={setKeyword} />
        </div>
      </section>

      {regionOpen && <RegionPicker onClose={() => setRegionOpen(false)} />}

      <CategoryTabs
        categories={categories}
        value={categoryCode}
        onChange={setCategoryCode}
        className="sticky top-0 z-20 -mx-5 bg-background/95 px-5 backdrop-blur md:-mx-8 md:px-8"
      />

      {error && <ErrorAlert message={error} />}

      {showRails && dueSoon.length >= RAIL_MIN_ITEMS && (
        <LeafletRail title="곧 마감돼요" description="사흘 안에 끝나는 혜택">
          {dueSoon.map((row) => card(row, "rail"))}
        </LeafletRail>
      )}
      {showRails && fresh.length >= RAIL_MIN_ITEMS && (
        <LeafletRail title="새로 올라왔어요" description="최근 사흘 사이 올라온 전단">
          {fresh.map((row) => card(row, "rail"))}
        </LeafletRail>
      )}

      <section className="flex flex-col gap-4" aria-label="전단 목록">
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-bold tracking-[-0.02em] md:text-xl">
            {debouncedKeyword.trim()
              ? `'${debouncedKeyword.trim()}' 검색 결과`
              : (selectedCategory?.name ?? (showRails ? "전체 혜택" : "이웃 가게 혜택"))}
          </h2>
          <div className="flex items-center gap-4">
            {/* 지도 키가 없는 환경에서는 목록만 쓴다. */}
            {KAKAO_JS_KEY && (
              <div
                role="group"
                aria-label="보기 방식"
                className="flex rounded-full border p-0.5 text-sm"
              >
                {VIEWS.map((option) => (
                  <button
                    key={option.value}
                    type="button"
                    onClick={() => setView(option.value)}
                    aria-pressed={view === option.value}
                    className={cn(
                      "min-h-9 cursor-pointer rounded-full px-3",
                      view === option.value
                        ? "bg-foreground font-bold text-background"
                        : "font-medium text-muted-foreground hover:text-foreground",
                    )}
                  >
                    {option.label}
                  </button>
                ))}
              </div>
            )}
            <div role="group" aria-label="정렬" className="flex items-center text-sm">
              {SORTS.map((option, index) => (
                <span key={option.value} className="flex items-center">
                  {index > 0 && <span className="mx-2 h-3 w-px bg-input" aria-hidden />}
                  <button
                    type="button"
                    onClick={() => void changeSort(option.value)}
                    aria-pressed={sort === option.value}
                    className={cn(
                      "min-h-10 cursor-pointer",
                      sort === option.value
                        ? "font-bold text-foreground"
                        : "font-medium text-muted-foreground hover:text-foreground",
                    )}
                  >
                    {option.label}
                  </button>
                </span>
              ))}
            </div>
          </div>
        </div>

        {leaflets !== null && leaflets.length === 0 ? (
          <div className="flex flex-col items-center gap-3 py-16 text-center">
            <p className="text-lg font-bold">
              {openCodes !== null && !openCodes.has(region.code)
                ? "아직 준비 중인 동네예요"
                : debouncedKeyword.trim()
                  ? "찾는 혜택이 없어요"
                  : selectedCategory
                    ? `아직 ${region.dong}에 ${selectedCategory.name} 전단이 없어요`
                    : `아직 ${region.dong}에 올라온 전단이 없어요`}
            </p>
            <p className="text-[15px] text-muted-foreground">
              다른 업종을 고르거나 가까운 동네를 함께 볼 수 있어요.
            </p>
            <button
              type="button"
              onClick={() => setRegionOpen(true)}
              className="mt-1 min-h-11 cursor-pointer rounded-full border px-5 text-[15px] font-medium hover:bg-muted"
            >
              동네 더 고르기
            </button>
            <StoreSuggestionForm regionCode={region.code} regionName={region.dong} />
          </div>
        ) : view === "map" && leaflets !== null ? (
          <LeafletMap
            leaflets={leaflets}
            renderCard={(row) => card(row, "rail")}
            onShowList={() => setView("list")}
          />
        ) : (
          <div className="grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 md:gap-x-5 md:gap-y-11">
            {leaflets === null
              ? // 불러오지 못했으면 뼈대 대신 위의 오류 안내만 남긴다.
                !error &&
                Array.from({ length: 8 }, (_, index) => <LeafletCardSkeleton key={index} />)
              : leaflets.map((row) => card(row, "grid"))}
          </div>
        )}
      </section>

      {(!isAuthenticated || isMerchant) && (
        <aside className="mt-6 flex flex-col gap-1 border-t pt-8 md:flex-row md:items-center md:justify-between">
          <div className="flex flex-col gap-1">
            <h2 className="text-base font-bold">가게 사장님이신가요?</h2>
            <p className="text-[15px] text-muted-foreground">
              전단 사진 한 장과 혜택, 기간만 적으면 이 동네 이웃에게 보여요. 등록은 무료예요.
            </p>
          </div>
          <Link
            to={isMerchant ? ROUTES.ownerLeafletNew : ROUTES.login}
            className="mt-2 flex min-h-11 items-center gap-1 self-start rounded-full bg-brand px-5 text-[15px] font-bold text-foreground hover:bg-brand/85 md:mt-0 md:self-auto"
          >
            전단 올리기
            <ChevronRight className="size-4" aria-hidden />
          </Link>
        </aside>
      )}
    </UserLayout>
  );
}
