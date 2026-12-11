import { client, unwrap } from "@/api/client";
import { toFileUrl } from "@/lib/fileUrl";
import type {
  AdminStoreDetail,
  AdminStoreSummary,
  IssueQueueItem,
  RejectRequest,
  ReviewQueueItem,
  StoreListQuery,
  SuggestionRegionGroup,
  SuggestionStatusChangeRequest,
  AdminCategory,
  AdminDashboard,
  OpenRegion,
  RegionSearchItem,
} from "@/features/admin/types";
import type { SuggestionStatus } from "@/features/suggestion/types";
import type { PageResponse } from "@/types/api";

// 서버가 먼저 요청한 건부터 내려 준다. 사진 주소는 /files/... 경로라 전체 주소로 바꾼다.
export async function getReviewQueue(): Promise<ReviewQueueItem[]> {
  const items = await unwrap<ReviewQueueItem[]>(client.get("/admin/reviews"));
  return items.map((item) => ({ ...item, imageUrls: item.imageUrls.map(toFileUrl) }));
}

export async function approveReview(reviewId: number): Promise<void> {
  await client.post(`/admin/reviews/${reviewId}/approve`);
}

// 사유는 사장님 화면에 그대로 보인다.
export async function rejectReview(reviewId: number, request: RejectRequest): Promise<void> {
  await client.post(`/admin/reviews/${reviewId}/reject`, request);
}

export function getStoreList(query: StoreListQuery): Promise<PageResponse<AdminStoreSummary>> {
  const keyword = query.keyword.trim();
  return unwrap<PageResponse<AdminStoreSummary>>(
    client.get("/admin/stores", {
      params: {
        keyword: keyword || undefined,
        status: query.status ?? undefined,
        page: query.page,
      },
    }),
  );
}

export function getStore(storeId: number): Promise<AdminStoreDetail> {
  return unwrap<AdminStoreDetail>(client.get(`/admin/stores/${storeId}`));
}

export async function suspendStore(storeId: number, reason: string): Promise<void> {
  await client.post(`/admin/stores/${storeId}/suspend`, { reason });
}

export async function resumeStore(storeId: number): Promise<void> {
  await client.post(`/admin/stores/${storeId}/resume`);
}

// 가장 오래된 신고가 있는 전단부터 내려 준다.
export async function getIssueQueue(): Promise<IssueQueueItem[]> {
  const items = await unwrap<IssueQueueItem[]>(client.get("/admin/issues"));
  return items.map((item) => ({ ...item, imageUrls: item.imageUrls.map(toFileUrl) }));
}

// 메모는 관리자 내부용이라 사장님에게 보이지 않는다.
export async function hideReportedLeaflet(leafletId: number, memo: string | null): Promise<void> {
  await client.post(`/admin/issues/leaflets/${leafletId}/hide`, { memo });
}

export async function dismissIssues(leafletId: number, memo: string | null): Promise<void> {
  await client.post(`/admin/issues/leaflets/${leafletId}/dismiss`, { memo });
}

// 추천 수가 많은 동네부터 내려 준다.
export function getStoreSuggestionList(
  status: SuggestionStatus | "ALL",
): Promise<SuggestionRegionGroup[]> {
  return unwrap(client.get("/admin/store-suggestions", { params: { status } }));
}

export async function changeStoreSuggestionStatus(
  request: SuggestionStatusChangeRequest,
): Promise<void> {
  await client.post("/admin/store-suggestions/status", request);
}

export function getDashboard(): Promise<AdminDashboard> {
  return unwrap(client.get("/admin/dashboard"));
}

export function getOpenRegionList(): Promise<OpenRegion[]> {
  return unwrap(client.get("/admin/regions/open"));
}

// 동 이름이나 시군구 이름. 최대 30개.
export function searchRegionList(keyword: string): Promise<RegionSearchItem[]> {
  return unwrap(client.get("/admin/regions", { params: { keyword } }));
}

export async function changeRegionOpen(code: string, open: boolean): Promise<void> {
  await client.put(`/admin/regions/${code}/open`, { open });
}

export function getCategoryList(): Promise<AdminCategory[]> {
  return unwrap(client.get("/admin/categories"));
}

export async function createCategory(code: string, name: string): Promise<void> {
  await client.post("/admin/categories", { code, name });
}

export async function changeCategoryName(id: number, name: string): Promise<void> {
  await client.put(`/admin/categories/${id}`, { name });
}

export async function changeCategoryActive(id: number, active: boolean): Promise<void> {
  await client.put(`/admin/categories/${id}/active`, { active });
}

// 지우지 않은 업종 id 전체를 새 순서로 보낸다.
export async function changeCategoryOrder(ids: number[]): Promise<void> {
  await client.put("/admin/categories/order", { ids });
}
