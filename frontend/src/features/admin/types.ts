import type { LeafletPhase, RejectReason } from "@/features/leaflets/types";
import type { StoreDetail, StoreStatus } from "@/features/owner/types";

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
  storePhone: string | null;
  storeId: number;
  firstLeaflet: boolean;
  // 게시 중 수정으로 다시 들어온 건
  reReview: boolean;
  startAt: string;
  endAt: string;
  requestedAt: string;
  // 원본 전단 사진 주소. 없으면 빈 배열.
  imageUrls: string[];
  regions: { code: string; name: string }[];
}

export interface RejectRequest {
  reason: RejectReason;
  memo: string | null;
}

// 백엔드 AdminStoreSummaryResponse 와 같다.
export interface AdminStoreSummary {
  id: number;
  name: string;
  businessNo: string;
  ceoName: string;
  roadAddress: string;
  status: StoreStatus;
  createdAt: string;
}

// 백엔드 AdminStoreDetailResponse 와 같다. leafletCounts 는 작성 중과 0개인 단계를 뺀다.
export interface AdminStoreDetail {
  store: StoreDetail;
  ownerName: string;
  ownerEmail: string;
  ownerPhone: string | null;
  createdAt: string;
  leafletCounts: Partial<Record<LeafletPhase, number>>;
  suspendReason: string | null;
  suspendedAt: string | null;
  suspendedBy: number | null;
}

export interface StoreListQuery {
  keyword: string;
  status: StoreStatus | null;
  page: number;
}
