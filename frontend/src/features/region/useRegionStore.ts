import { create } from "zustand";
import { persist } from "zustand/middleware";
import { DEFAULT_REGION, MAX_REGIONS, type Region } from "@/features/region/regions";

interface RegionState {
  // 고른 동네(최대 2곳). 비로그인 사용자도 쓰므로 이 기기에만 저장한다.
  regions: Region[];
  // 지금 보고 있는 동네의 regions 내 위치
  current: number;
  setRegions: (regions: Region[]) => void;
  select: (index: number) => void;
}

const initialState = { regions: [DEFAULT_REGION], current: 0 };

export const useRegionStore = create<RegionState>()(
  persist(
    (set) => ({
      ...initialState,
      setRegions: (regions) => {
        const unique = regions.filter(
          (region, index) => regions.findIndex((other) => other.code === region.code) === index,
        );
        const next = unique.slice(0, MAX_REGIONS);
        set({ regions: next.length > 0 ? next : [DEFAULT_REGION], current: 0 });
      },
      select: (index) => set({ current: index }),
    }),
    {
      name: "dongjeon-region",
      partialize: ({ regions, current }) => ({ regions, current }),
      // 버전 0 은 법정동코드 없이 이름만 저장했으므로 기본 동네로 되돌린다.
      version: 1,
      migrate: () => initialState,
    },
  ),
);

export function useCurrentRegion(): Region {
  return useRegionStore((s) => s.regions[s.current] ?? s.regions[0] ?? DEFAULT_REGION);
}
