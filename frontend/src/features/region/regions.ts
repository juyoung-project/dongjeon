// 서비스 지역 읍면동(백엔드 regions 테이블, 법정동 기준)
export interface Region {
  // 법정동코드 10자리
  code: string;
  sido: string;
  // 세종특별자치시처럼 시군구가 없으면 null
  sigungu: string | null;
  dong: string;
}

// 처음 열었을 때 보여 줄 동네(대전광역시 유성구 봉명동의 법정동코드)
export const DEFAULT_REGION: Region = {
  code: "3020011100",
  sido: "대전광역시",
  sigungu: "유성구",
  dong: "봉명동",
};

// 집·회사처럼 최대 2곳(기획서 7.1)
export const MAX_REGIONS = 2;

export function regionLabel(region: Region): string {
  return region.sigungu ? `${region.sigungu} ${region.dong}` : region.dong;
}

export interface RegionGroup {
  sido: string;
  // 시군구, 없으면 시도
  name: string;
  regions: Region[];
}

// 서버가 시도·시군구·동 순으로 정렬해 내려준 목록을 시군구별로 묶는다. 중구처럼 시도마다 겹치는 이름이 있어 시도까지 본다.
export function groupRegions(regions: Region[]): RegionGroup[] {
  const groups: RegionGroup[] = [];
  for (const region of regions) {
    const name = region.sigungu ?? region.sido;
    const last = groups[groups.length - 1];
    if (last?.sido === region.sido && last.name === name) last.regions.push(region);
    else groups.push({ sido: region.sido, name, regions: [region] });
  }
  return groups;
}
