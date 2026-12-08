import type { RejectReason } from "@/features/leaflets/types";

// 승인 대기 중인 심사 요청 한 건 (leaflet_reviews.status = PENDING)
export interface ReviewQueueItem {
  reviewId: number;
  leafletId: number;
  categoryCode: string;
  title: string;
  summary: string;
  description: string | null;
  linkUrl: string | null;
  storeName: string;
  storeAddress: string;
  // 이 가게가 처음 올린 전단이면 더 꼼꼼히 본다.
  firstLeaflet: boolean;
  startAt: string;
  endAt: string;
  radiusM: number;
  requestedAt: string;
  // 원본 전단 이미지 주소. 아직 없으면 null.
  imageUrl: string | null;
}

export interface RejectRequest {
  reason: RejectReason;
  memo: string | null;
}
