import { client, unwrap } from "@/api/client";
import { getDeviceId } from "@/lib/deviceId";
import type {
  Category,
  EndedLeaflet,
  IssueCreateRequest,
  LeafletCardItem,
  LeafletDetail,
  LeafletEventSource,
  LeafletEventType,
  LeafletSort,
  SavedLeaflet,
} from "@/features/leaflets/types";

export interface Coordinates {
  lat: number;
  lng: number;
}

export interface LeafletListQuery {
  regionCode: string;
  // null 이면 전체 업종
  categoryCode: string | null;
  keyword: string;
  sort: LeafletSort;
  // NEAR 정렬과 거리 표시에 쓴다. 요청 파라미터로만 보낸다.
  position: Coordinates | null;
}

export interface LeafletEventInput {
  leafletId: number;
  eventType: LeafletEventType;
  source: LeafletEventSource | null;
  distanceM: number | null;
}

export async function getCategoryList(): Promise<Category[]> {
  return unwrap(client.get("/categories"));
}

export async function getLeafletList(
  query: LeafletListQuery,
  signal?: AbortSignal,
): Promise<LeafletCardItem[]> {
  const keyword = query.keyword.trim();
  return unwrap(
    client.get("/leaflets", {
      params: {
        regionCode: query.regionCode,
        categoryCode: query.categoryCode ?? undefined,
        keyword: keyword === "" ? undefined : keyword,
        sort: query.sort,
        lat: query.position?.lat,
        lng: query.position?.lng,
      },
      signal,
    }),
  );
}

// 기간이 끝난 승인 전단일 때만 응답하고, 그 밖은 404 다.
export function getEndedLeaflet(leafletId: number): Promise<EndedLeaflet> {
  return unwrap(client.get(`/leaflets/${leafletId}/ended`));
}

export async function getLeaflet(
  leafletId: number,
  position: Coordinates | null,
): Promise<LeafletDetail> {
  return unwrap(
    client.get(`/leaflets/${leafletId}`, {
      params: { lat: position?.lat, lng: position?.lng },
    }),
  );
}

// 기록 실패가 화면 동작을 막지 않도록 오류를 삼킨다.
export async function recordLeafletEvent(event: LeafletEventInput): Promise<void> {
  try {
    await client.post("/leaflet-events", {
      eventId: crypto.randomUUID(),
      deviceId: getDeviceId(),
      ...event,
    });
  } catch {
    return;
  }
}

export async function saveLeaflet(leafletId: number): Promise<void> {
  await unwrap(
    client.put(`/leaflets/${leafletId}/save`, null, { headers: { "X-Device-Id": getDeviceId() } }),
  );
}

export async function unsaveLeaflet(leafletId: number): Promise<void> {
  await unwrap(
    client.delete(`/leaflets/${leafletId}/save`, { headers: { "X-Device-Id": getDeviceId() } }),
  );
}

export async function getSavedLeafletList(): Promise<SavedLeaflet[]> {
  return unwrap(client.get("/users/me/saved-leaflets"));
}

// 로그인 없이도 알릴 수 있다. 같은 기기는 한 전단에 한 번만 받는다(409).
export async function createIssue(leafletId: number, request: IssueCreateRequest): Promise<void> {
  await unwrap(
    client.post(`/leaflets/${leafletId}/issues`, request, {
      headers: { "X-Device-Id": getDeviceId() },
    }),
  );
}
