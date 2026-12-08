// 백엔드 전단 API 가 생기기 전까지 임시 데이터(src/mocks)로 답한다. API 가 생기면 함수 본문만 client 호출로 바꾼다.
import { categories, leafletCards } from "@/mocks/db";
import type { Category, LeafletCardItem, LeafletSort } from "@/features/leaflets/types";
import type { Region } from "@/features/region/regions";

export interface NearbyLeafletQuery {
  region: Region;
  // null 이면 전체 업종
  categoryCode: string | null;
  keyword: string;
  sort: LeafletSort;
}

export async function getCategories(): Promise<Category[]> {
  return categories.map((category) => ({ ...category }));
}

// 임시 데이터는 동네와 관계없이 같은 목록을 돌려준다.
export async function getNearbyLeaflets(query: NearbyLeafletQuery): Promise<LeafletCardItem[]> {
  const keyword = query.keyword.trim();
  const rows = leafletCards.filter(
    (leaflet) =>
      (query.categoryCode === null || leaflet.categoryCode === query.categoryCode) &&
      (keyword === "" ||
        [leaflet.title, leaflet.summary, leaflet.storeName].some((text) => text.includes(keyword))),
  );
  const sorted = [...rows].sort((a, b) =>
    query.sort === "due" ? a.endAt.localeCompare(b.endAt) : a.distanceM - b.distanceM,
  );
  return sorted.map((leaflet) => ({ ...leaflet }));
}

export async function setLeafletSaved(leafletId: number, saved: boolean): Promise<void> {
  const leaflet = leafletCards.find((row) => row.id === leafletId);
  if (leaflet) leaflet.saved = saved;
}
