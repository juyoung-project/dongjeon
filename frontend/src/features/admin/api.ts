import { client, unwrap } from "@/api/client";
import { toFileUrl } from "@/lib/fileUrl";
import type {
  AdminStoreDetail,
  AdminStoreSummary,
  RejectRequest,
  ReviewQueueItem,
  StoreListQuery,
} from "@/features/admin/types";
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
