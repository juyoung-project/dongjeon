import { useEffect, useRef, useState } from "react";
import { Check, ChevronLeft, ChevronRight, MapPin, Search, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { getServiceRegions } from "@/features/region/api";
import {
  DEFAULT_REGION,
  MAX_REGIONS,
  groupRegions,
  regionLabel,
  type Region,
  type RegionGroup,
} from "@/features/region/regions";
import { useRegionStore } from "@/features/region/useRegionStore";
import { cn } from "@/lib/utils";

interface RegionPickerProps {
  onClose: () => void;
}

// 전국 검색은 결과가 수천 개가 될 수 있어 앞쪽만 보여 준다.
const SEARCH_LIMIT = 100;

// 둘러보기는 시도 → 시군구 → 동을 한 단계씩 보여 준다. null 이면 둘러보기가 아니라 근처 동네를 보여 준다.
type BrowseStep =
  { level: "sido" } | { level: "group"; sido: string } | { level: "dong"; group: RegionGroup };

const groupOf = (groups: RegionGroup[], region: Region): RegionGroup | undefined =>
  groups.find((g) => g.sido === region.sido && g.name === (region.sigungu ?? region.sido));

// 좁은 화면은 전체 화면 목록(앱 시안), 넓은 화면은 홈 안의 펼침 영역에 알약 버튼(웹 시안)으로 보인다.
export function RegionPicker({ onClose }: RegionPickerProps) {
  const savedRegions = useRegionStore((s) => s.regions);
  const setRegions = useRegionStore((s) => s.setRegions);
  const [picked, setPicked] = useState<Region[]>(savedRegions);
  const [groups, setGroups] = useState<RegionGroup[] | null>(null);
  const [loadError, setLoadError] = useState(false);
  const [keyword, setKeyword] = useState("");
  const [browse, setBrowse] = useState<BrowseStep | null>(null);
  const searchRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    getServiceRegions()
      .then((regions) => setGroups(groupRegions(regions)))
      .catch(() => setLoadError(true));
  }, []);

  // 대부분 동 이름을 알고 있어 검색부터 쓰게 한다. 좁은 화면은 키보드가 목록을 가리므로 자동으로 열지 않는다.
  useEffect(() => {
    if (window.matchMedia("(min-width: 768px)").matches) searchRef.current?.focus();
  }, []);

  const isPicked = (region: Region) => picked.some((p) => p.code === region.code);

  // 3번째를 고르면 가장 먼저 고른 동네가 빠진다.
  const toggle = (region: Region) =>
    setPicked((prev) =>
      isPicked(region)
        ? prev.filter((p) => p.code !== region.code)
        : [...prev, region].slice(-MAX_REGIONS),
    );

  const trimmed = keyword.trim();
  const matches = trimmed
    ? (groups ?? []).flatMap((g) => g.regions.filter((region) => region.dong.includes(trimmed)))
    : [];

  const anchor = picked[0] ?? savedRegions[0] ?? DEFAULT_REGION;
  const nearbyGroup = groups ? groupOf(groups, anchor) : undefined;
  const sidos = [...new Set(groups?.map((g) => g.sido) ?? [])];

  const confirm = () => {
    setRegions(picked);
    onClose();
  };

  const regionButton = (region: Region, withArea: boolean) => {
    const on = isPicked(region);
    return (
      <button
        key={region.code}
        type="button"
        onClick={() => toggle(region)}
        aria-pressed={on}
        className={cn(
          "flex min-h-14 shrink-0 cursor-pointer items-center justify-between border-b border-[#F3F3F1] px-5 text-left text-base md:min-h-11 md:rounded-full md:border md:px-4 md:text-[15px]",
          on
            ? "bg-brand-tint font-bold md:border-brand md:bg-brand"
            : "bg-background md:border-border md:hover:bg-muted",
        )}
      >
        <span>
          {withArea && (
            <span className="mr-1 font-normal text-muted-foreground">
              {region.sido} {region.sigungu}
            </span>
          )}
          {region.dong}
        </span>
        <span
          className={cn(
            "ml-3 flex size-6 shrink-0 items-center justify-center rounded-full md:hidden",
            on ? "bg-point" : "border-[1.5px] border-input",
          )}
        >
          {on && <Check className="size-4 text-white" strokeWidth={3} aria-hidden />}
        </span>
      </button>
    );
  };

  const stepButton = (label: string, onClick: () => void, key: string) => (
    <button
      key={key}
      type="button"
      onClick={onClick}
      className="flex min-h-14 shrink-0 cursor-pointer items-center justify-between border-b border-[#F3F3F1] px-5 text-left text-base md:min-h-11 md:gap-1 md:rounded-full md:border md:border-border md:px-4 md:text-[15px] md:hover:bg-muted"
    >
      {label}
      <ChevronRight className="size-5 text-muted-foreground md:size-4" aria-hidden />
    </button>
  );

  const sectionTitle =
    "px-5 pt-5 pb-2 text-sm font-bold text-secondary-foreground md:w-full md:px-0 md:pt-0 md:pb-0";
  const optionArea = "flex flex-col md:flex-row md:flex-wrap md:gap-2";

  let body;
  if (loadError) {
    body = (
      <p className="px-5 py-6 text-sm text-destructive md:px-0">
        동네 목록을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.
      </p>
    );
  } else if (groups === null) {
    body = (
      <p className="px-5 py-6 text-sm text-muted-foreground md:px-0">
        동네 목록을 불러오는 중이에요.
      </p>
    );
  } else if (trimmed) {
    body = (
      <>
        <p className={sectionTitle}>
          {matches.length === 0
            ? "찾는 동네가 없어요. 동 이름을 다시 확인해 주세요."
            : `검색 결과 ${matches.length}곳`}
        </p>
        <div className={optionArea}>
          {matches.slice(0, SEARCH_LIMIT).map((r) => regionButton(r, true))}
        </div>
        {matches.length > SEARCH_LIMIT && (
          <p className="px-5 py-4 text-[13px] text-muted-foreground md:px-0">
            {matches.length - SEARCH_LIMIT}곳이 더 있어요. 동 이름을 더 적어 주세요.
          </p>
        )}
      </>
    );
  } else if (browse === null) {
    body = (
      <>
        {nearbyGroup && (
          <>
            <p className={cn(sectionTitle, "flex items-center gap-1.5")}>
              <MapPin className="size-4 text-point" aria-hidden />
              {nearbyGroup.sido === nearbyGroup.name
                ? nearbyGroup.name
                : `${nearbyGroup.sido} ${nearbyGroup.name}`}
            </p>
            <div className={optionArea}>
              {nearbyGroup.regions.map((r) => regionButton(r, false))}
            </div>
          </>
        )}
        <div className="md:pt-2">
          {stepButton("다른 지역에서 고르기", () => setBrowse({ level: "sido" }), "browse")}
        </div>
      </>
    );
  } else {
    const crumbs: { label: string; step: BrowseStep | null }[] = [
      { label: "근처 동네", step: null },
    ];
    if (browse.level !== "sido") crumbs.push({ label: "전국", step: { level: "sido" } });
    if (browse.level === "dong")
      crumbs.push({ label: browse.group.sido, step: { level: "group", sido: browse.group.sido } });
    const current =
      browse.level === "sido" ? "전국" : browse.level === "group" ? browse.sido : browse.group.name;

    body = (
      <>
        <nav
          aria-label="지역 단계"
          className="flex flex-wrap items-center gap-1 px-5 pt-4 pb-2 text-sm md:w-full md:px-0 md:pt-0 md:pb-0"
        >
          {crumbs.map((crumb) => (
            <span key={crumb.label} className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => setBrowse(crumb.step)}
                className="min-h-9 cursor-pointer rounded-md px-1 text-secondary-foreground underline-offset-4 hover:underline"
              >
                {crumb.label}
              </button>
              <ChevronRight className="size-3.5 text-muted-foreground" aria-hidden />
            </span>
          ))}
          <span className="px-1 font-bold" aria-current="page">
            {current}
          </span>
        </nav>
        <div className={optionArea}>
          {browse.level === "sido" &&
            sidos.map((sido) =>
              stepButton(
                sido,
                () => {
                  // 세종처럼 시군구가 없는 시도는 묶음이 하나뿐이라 바로 동으로 간다.
                  const sidoGroups = groups.filter((g) => g.sido === sido);
                  setBrowse(
                    sidoGroups.length === 1
                      ? { level: "dong", group: sidoGroups[0] }
                      : { level: "group", sido },
                  );
                },
                sido,
              ),
            )}
          {browse.level === "group" &&
            groups
              .filter((g) => g.sido === browse.sido)
              .map((g) =>
                stepButton(
                  g.name,
                  () => setBrowse({ level: "dong", group: g }),
                  `${g.sido} ${g.name}`,
                ),
              )}
          {browse.level === "dong" && browse.group.regions.map((r) => regionButton(r, false))}
        </div>
      </>
    );
  }

  return (
    <section
      aria-label="동네 선택"
      className="fixed inset-0 z-50 flex flex-col bg-background pt-[env(safe-area-inset-top)] md:static md:z-auto md:gap-4 md:rounded-[18px] md:border md:px-8 md:py-7"
    >
      <div className="px-3 pt-3.5 md:hidden">
        <Button variant="ghost" size="icon" onClick={onClose} aria-label="뒤로">
          <ChevronLeft className="size-6" />
        </Button>
      </div>

      <div className="flex flex-col gap-3 px-5 pb-3.5 md:flex-row md:flex-wrap md:items-center md:px-0 md:pb-0">
        <div className="flex flex-col gap-1 md:mr-auto">
          <h2 className="text-[22px] leading-snug font-bold md:text-lg">
            어느 동네 혜택을 볼까요?
          </h2>
          <span className="text-[15px] text-secondary-foreground md:text-sm">
            집이랑 회사처럼 {MAX_REGIONS}곳까지 고를 수 있어요
          </span>
        </div>
        <label className="flex h-[50px] items-center gap-2.5 rounded-[14px] bg-muted px-4 focus-within:ring-2 focus-within:ring-ring md:h-11 md:w-80">
          <Search className="size-5 text-muted-foreground" aria-hidden />
          <span className="sr-only">동 이름 검색</span>
          <input
            ref={searchRef}
            type="text"
            enterKeyHint="search"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="동 이름 검색 (예: 둔산동)"
            className="min-w-0 flex-1 bg-transparent text-base outline-none"
          />
          {keyword && (
            <button
              type="button"
              onClick={() => {
                setKeyword("");
                searchRef.current?.focus();
              }}
              aria-label="검색어 지우기"
              className="flex size-8 cursor-pointer items-center justify-center rounded-full text-muted-foreground hover:bg-background"
            >
              <X className="size-4" aria-hidden />
            </button>
          )}
        </label>
      </div>

      <div className="flex min-h-0 flex-1 flex-col overflow-y-auto border-t md:max-h-80 md:gap-3 md:border-t md:border-dashed md:pt-4">
        {body}
      </div>

      <div className="flex flex-col gap-3 border-t px-5 pt-3.5 pb-[max(1.5rem,env(safe-area-inset-bottom))] md:flex-row md:items-center md:px-0 md:pt-4 md:pb-0">
        <div className="flex min-h-9 flex-wrap items-center gap-2 md:mr-auto">
          <span className="text-sm font-bold text-secondary-foreground">
            내 동네 {picked.length}/{MAX_REGIONS}
          </span>
          {picked.length === 0 && (
            <span className="text-sm text-muted-foreground">위에서 동네를 골라 주세요</span>
          )}
          {picked.map((region) => (
            <button
              key={region.code}
              type="button"
              onClick={() => toggle(region)}
              aria-label={`${regionLabel(region)} 빼기`}
              className="flex h-9 cursor-pointer items-center gap-1 rounded-full bg-brand-soft pr-2.5 pl-3.5 text-sm font-medium text-brand-strong"
            >
              {regionLabel(region)}
              <X className="size-3.5" aria-hidden />
            </button>
          ))}
        </div>
        <div className="flex gap-2">
          <Button variant="outline" size="lg" onClick={onClose} className="hidden md:inline-flex">
            닫기
          </Button>
          <Button
            size="lg"
            onClick={confirm}
            disabled={picked.length === 0}
            className="bg-brand text-foreground hover:bg-brand/85 h-[54px] flex-1 text-[17px] font-bold md:h-12 md:flex-none md:text-base"
          >
            이 동네로 볼게요
          </Button>
        </div>
      </div>
    </section>
  );
}
