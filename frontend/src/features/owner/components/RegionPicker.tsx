import { useState } from "react";
import { Search, X } from "lucide-react";
import { Input } from "@/components/ui/input";
import { regionLabel, type Region } from "@/features/region/regions";
import { MAX_LEAFLET_REGIONS } from "@/features/owner/leafletInput";
import { cn } from "@/lib/utils";

interface RegionPickerProps {
  regions: Region[];
  // 가게가 있는 동의 법정동코드. 검색하지 않을 때 이 동이 속한 시군구의 동네를 보여 준다.
  storeRegionCode: string | null;
  value: string[];
  onChange: (codes: string[]) => void;
}

// 전국 검색은 결과가 수천 개가 될 수 있어 앞쪽만 보여 준다.
const SEARCH_LIMIT = 100;
// 법정동코드 앞 5자리가 시군구다.
const SIGUNGU_CODE_LENGTH = 5;

function matchesKeyword(region: Region, tokens: string[]): boolean {
  const text = `${region.sido} ${region.sigungu ?? ""} ${region.dong}`;
  return tokens.every((token) => text.includes(token));
}

export function RegionPicker({ regions, storeRegionCode, value, onChange }: RegionPickerProps) {
  const [keyword, setKeyword] = useState("");
  const full = value.length >= MAX_LEAFLET_REGIONS;

  const toggle = (code: string) => {
    if (value.includes(code)) onChange(value.filter((c) => c !== code));
    else if (!full) onChange([...value, code]);
  };

  const selected = value
    .map((code) => regions.find((region) => region.code === code))
    .filter((region): region is Region => region !== undefined);

  const tokens = keyword.trim().split(/\s+/).filter(Boolean);
  const storeRegion = regions.find((region) => region.code === storeRegionCode);
  const nearby = storeRegion
    ? regions.filter(
        (region) =>
          region.code.slice(0, SIGUNGU_CODE_LENGTH) ===
          storeRegion.code.slice(0, SIGUNGU_CODE_LENGTH),
      )
    : [];
  const matches =
    tokens.length > 0 ? regions.filter((region) => matchesKeyword(region, tokens)) : [];
  const options = tokens.length > 0 ? matches.slice(0, SEARCH_LIMIT) : nearby;

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-baseline justify-between">
        <span className="text-sm font-bold">보여줄 동네</span>
        <span className="text-[13px] text-muted-foreground">
          {value.length}/{MAX_LEAFLET_REGIONS}곳 선택
        </span>
      </div>

      {selected.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {selected.map((region) => (
            <button
              key={region.code}
              type="button"
              onClick={() => toggle(region.code)}
              aria-label={`${regionLabel(region)} 빼기`}
              className="flex h-9 cursor-pointer items-center gap-1 rounded-full border border-brand bg-brand px-3 text-sm font-bold"
            >
              {regionLabel(region)}
              <X className="size-4" aria-hidden />
            </button>
          ))}
        </div>
      )}

      <div className="relative">
        <Search
          className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
          aria-hidden
        />
        <Input
          type="search"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          // 전단 폼 안이라 Enter 가 폼 제출로 이어지지 않게 막는다.
          onKeyDown={(e) => {
            if (e.key === "Enter") e.preventDefault();
          }}
          placeholder="동 이름으로 찾기 (예: 봉명동, 유성구 궁동)"
          aria-label="동네 검색"
          className="pl-9"
        />
      </div>

      <div className="flex max-h-64 flex-col gap-1.5 overflow-y-auto rounded-xl border p-3">
        <span className="text-xs font-bold text-muted-foreground">
          {tokens.length > 0
            ? matches.length > SEARCH_LIMIT
              ? `검색 결과 ${matches.length}곳 중 앞 ${SEARCH_LIMIT}곳`
              : `검색 결과 ${matches.length}곳`
            : storeRegion
              ? `가게가 있는 ${storeRegion.sigungu ?? storeRegion.sido}`
              : "동 이름을 검색해 골라 주세요"}
        </span>
        {options.length > 0 && (
          <div className="flex flex-wrap gap-1.5">
            {options.map((region) => {
              const active = value.includes(region.code);
              return (
                <button
                  key={region.code}
                  type="button"
                  onClick={() => toggle(region.code)}
                  disabled={!active && full}
                  aria-pressed={active}
                  className={cn(
                    "h-9 cursor-pointer rounded-full border px-3 text-sm disabled:cursor-not-allowed disabled:opacity-40",
                    active
                      ? "border-brand bg-brand font-bold"
                      : "border-border bg-background font-medium",
                  )}
                >
                  {/* 검색 결과는 전국이라 같은 시군구·동 이름이 여러 곳일 수 있어 시도까지 붙인다. */}
                  {tokens.length > 0 ? `${region.sido} ${regionLabel(region)}` : region.dong}
                </button>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
