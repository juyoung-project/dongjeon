import { useEffect, useState } from "react";
import { Check, ChevronLeft, Search, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { getServiceRegions } from "@/features/region/api";
import {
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

// 좁은 화면은 전체 화면(앱 시안), 넓은 화면은 홈 안의 펼침 영역(웹 시안)으로 보인다.
const SEARCH_LIMIT = 100;

export function RegionPicker({ onClose }: RegionPickerProps) {
  const savedRegions = useRegionStore((s) => s.regions);
  const setRegions = useRegionStore((s) => s.setRegions);
  const [picked, setPicked] = useState<Region[]>(savedRegions);
  const [groups, setGroups] = useState<RegionGroup[] | null>(null);
  const [loadError, setLoadError] = useState(false);
  const [sido, setSido] = useState(savedRegions[0]?.sido ?? null);
  const [groupName, setGroupName] = useState<string | null>(null);
  const [keyword, setKeyword] = useState("");

  useEffect(() => {
    getServiceRegions()
      .then((regions) => setGroups(groupRegions(regions)))
      .catch(() => setLoadError(true));
  }, []);

  const sidos = [...new Set(groups?.map((g) => g.sido) ?? [])];
  const currentSido = sido !== null && sidos.includes(sido) ? sido : (sidos[0] ?? null);
  const sidoGroups = groups?.filter((g) => g.sido === currentSido) ?? [];
  const savedGroup = savedRegions[0]?.sigungu ?? savedRegions[0]?.sido;
  const group =
    sidoGroups.find((g) => g.name === (groupName ?? savedGroup)) ?? sidoGroups[0] ?? null;

  const isPicked = (region: Region) => picked.some((p) => p.code === region.code);

  // 3번째를 고르면 가장 먼저 고른 동네가 빠진다.
  const toggle = (region: Region) =>
    setPicked((prev) =>
      isPicked(region)
        ? prev.filter((p) => p.code !== region.code)
        : [...prev, region].slice(-MAX_REGIONS),
    );

  const trimmed = keyword.trim();
  // 전국 검색은 결과가 수천 개가 될 수 있어 앞쪽만 보여 준다.
  const matches = trimmed
    ? (groups ?? []).flatMap((g) => g.regions.filter((region) => region.dong.includes(trimmed)))
    : [];
  const options: Region[] = trimmed ? matches.slice(0, SEARCH_LIMIT) : (group?.regions ?? []);

  const confirm = () => {
    setRegions(picked);
    onClose();
  };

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
        <label className="flex h-[50px] items-center gap-2.5 rounded-[14px] bg-muted px-4 md:h-11 md:w-72">
          <Search className="size-5 text-muted-foreground" aria-hidden />
          <span className="sr-only">동 이름 검색</span>
          <input
            type="search"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="동 이름 검색 (예: 둔산동)"
            className="min-w-0 flex-1 bg-transparent text-base outline-none"
          />
        </label>
      </div>

      <div className="flex min-h-0 flex-1 border-t md:flex-col md:gap-3 md:border-0">
        {!trimmed && (
          <div className="flex w-28 shrink-0 flex-col overflow-y-auto bg-[#F7F7F5] md:w-auto md:flex-row md:flex-wrap md:gap-2 md:bg-transparent">
            <label className="px-3 pt-3 pb-1.5 md:p-0">
              <span className="sr-only">시도</span>
              <select
                value={currentSido ?? ""}
                onChange={(e) => {
                  setSido(e.target.value);
                  setGroupName(null);
                }}
                className="h-10 w-full rounded-lg border bg-background px-2 text-sm md:h-11 md:rounded-full md:px-4 md:text-[15px]"
              >
                {sidos.map((name) => (
                  <option key={name} value={name}>
                    {name}
                  </option>
                ))}
              </select>
            </label>
            {sidoGroups.map((g) => (
              <button
                key={`${g.sido} ${g.name}`}
                type="button"
                onClick={() => setGroupName(g.name)}
                aria-pressed={g === group}
                className={cn(
                  "min-h-[54px] cursor-pointer px-4 text-left text-base md:min-h-11 md:rounded-full md:border md:text-[15px]",
                  g === group
                    ? "bg-background font-bold shadow-[inset_3px_0_0_#FFB020] md:border-primary md:bg-primary md:text-primary-foreground md:shadow-none"
                    : "text-secondary-foreground md:bg-background md:text-foreground",
                )}
              >
                {g.name}
              </button>
            ))}
          </div>
        )}

        <div className="flex min-w-0 flex-1 flex-col overflow-y-auto md:flex-row md:flex-wrap md:gap-2 md:border-t md:border-dashed md:pt-3.5">
          {loadError && (
            <p className="px-5 py-6 text-sm text-destructive md:px-0">
              동네 목록을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.
            </p>
          )}
          {!loadError && groups === null && (
            <p className="px-5 py-6 text-sm text-muted-foreground md:px-0">
              동네 목록을 불러오는 중이에요.
            </p>
          )}
          {groups !== null && options.length === 0 && (
            <p className="px-5 py-6 text-sm text-muted-foreground md:px-0">
              {trimmed ? "찾는 동네가 없어요." : "아직 서비스하는 동네가 없어요."}
            </p>
          )}
          {matches.length > SEARCH_LIMIT && (
            <p className="order-last px-5 py-4 text-[13px] text-muted-foreground md:w-full md:px-0">
              {matches.length - SEARCH_LIMIT}곳이 더 있어요. 동 이름을 더 적어 주세요.
            </p>
          )}
          {options.map((region) => {
            const on = isPicked(region);
            return (
              <button
                key={region.code}
                type="button"
                onClick={() => toggle(region)}
                aria-pressed={on}
                className={cn(
                  "flex min-h-14 cursor-pointer items-center justify-between border-b border-[#F3F3F1] px-5 text-left text-base md:min-h-11 md:rounded-full md:border md:px-4 md:text-[15px]",
                  on
                    ? "bg-brand-tint font-bold md:border-brand md:bg-brand"
                    : "bg-background md:border-border",
                )}
              >
                <span>
                  {trimmed && (
                    <span className="mr-1 text-muted-foreground">
                      {region.sido} {region.sigungu}
                    </span>
                  )}
                  {region.dong}
                </span>
                <span
                  className={cn(
                    "ml-3 flex size-6 items-center justify-center rounded-full md:hidden",
                    on ? "bg-point" : "border-[1.5px] border-input",
                  )}
                >
                  {on && <Check className="size-4 text-white" strokeWidth={3} aria-hidden />}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      <div className="flex flex-col gap-3 border-t px-5 pt-3.5 pb-[max(1.5rem,env(safe-area-inset-bottom))] md:flex-row md:items-center md:px-0 md:pt-4 md:pb-0">
        <div className="flex min-h-9 flex-wrap items-center gap-2 md:mr-auto">
          <span className="text-sm font-bold text-secondary-foreground">
            내 동네 {picked.length}/{MAX_REGIONS}
          </span>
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
            className="h-[54px] flex-1 text-[17px] font-bold md:h-12 md:flex-none md:text-base"
          >
            이 동네로 볼게요
          </Button>
        </div>
      </div>
    </section>
  );
}
