// 전단 API 가 생기기 전까지 전단 함수는 임시 데이터(src/mocks)로 답한다. API 가 생기면 함수 본문만 client 호출로 바꾼다.
import { client, unwrap } from "@/api/client";
import { isApiError } from "@/api/errors";
import { categories, ownerLeaflets, ownerWeeklyStats } from "@/mocks/db";
import type {
  LeafletCreateRequest,
  OwnerLeaflet,
  OwnerWeeklyStats,
  StoreCreateRequest,
  StoreDetail,
  StoreUpdateRequest,
} from "@/features/owner/types";

// 일반 회원이 가게를 등록하면 서버가 역할을 사장님으로 바꾼다. 등록한 가게 id 를 돌려준다.
export async function createStore(body: StoreCreateRequest): Promise<number> {
  return unwrap(client.post("/stores", body));
}

export async function getMyStore(): Promise<StoreDetail> {
  return unwrap(client.get("/stores/me"));
}

// 가게가 없는 관리자 계정은 가게 없음(null)으로 다룬다.
export async function getMyStoreOrNull(): Promise<StoreDetail | null> {
  try {
    return await getMyStore();
  } catch (e) {
    if (isApiError(e) && e.code === "S404") return null;
    throw e;
  }
}

export async function updateMyStore(body: StoreUpdateRequest): Promise<void> {
  await client.patch("/stores/me", body);
}

export async function getMyLeaflets(): Promise<OwnerLeaflet[]> {
  return ownerLeaflets.map((leaflet) => ({ ...leaflet }));
}

export async function getMyWeeklyStats(): Promise<OwnerWeeklyStats> {
  return { ...ownerWeeklyStats, daily: ownerWeeklyStats.daily.map((day) => ({ ...day })) };
}

export async function createLeaflet(request: LeafletCreateRequest): Promise<number> {
  const id = Math.max(0, ...ownerLeaflets.map((leaflet) => leaflet.id)) + 1;
  ownerLeaflets.unshift({
    id,
    categoryCode: categories.find((category) => category.id === request.categoryId)?.code ?? "",
    title: request.title,
    summary: request.summary,
    phase: request.requestReview ? "PENDING" : "DRAFT",
    startAt: request.startAt,
    endAt: request.endAt,
    viewCount: 0,
    saveCount: 0,
    requestedAt: request.requestReview ? new Date().toISOString().slice(0, 19) : null,
    rejectReason: null,
    rejectMemo: null,
  });
  return id;
}
