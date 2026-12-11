import type { IssueReason, LeafletPhase, RejectReason } from "@/features/leaflets/types";
import type { StoreDetail, StoreStatus, StoreSummary } from "@/features/owner/types";
import type { SuggestionStatus } from "@/features/suggestion/types";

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
  // 이 전단에 받음 상태로 남은 신고(오래된 순). 없으면 빈 배열.
  issues: AdminIssue[];
}

// 백엔드 IssueResponse 와 같다.
export interface AdminIssue {
  id: number;
  reason: IssueReason;
  detail: string | null;
  createdAt: string;
  loggedIn: boolean;
}

// 받음 상태 신고를 전단 단위로 묶은 한 건 (백엔드 IssueQueueItemResponse)
export interface IssueQueueItem {
  leafletId: number;
  phase: LeafletPhase;
  categoryCode: string;
  title: string;
  summary: string;
  description: string | null;
  linkUrl: string | null;
  startAt: string;
  endAt: string;
  imageUrls: string[];
  storeId: number;
  storeName: string;
  storePhone: string | null;
  storeStatus: StoreStatus;
  issues: AdminIssue[];
  // 게시 중·예약일 때만 내릴 수 있다
  hideable: boolean;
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
  // 같은 사장님의 다른 가게, 등록순
  otherStores: StoreSummary[];
}

export interface StoreListQuery {
  keyword: string;
  status: StoreStatus | null;
  page: number;
}

// 같은 동·같은 가게(정규화 이름)·같은 상태의 추천 묶음 (백엔드 SuggestionStoreGroupResponse)
export interface SuggestionStoreGroup {
  // 가장 최근 추천의 원래 이름
  name: string;
  // 상태 변경 요청에 그대로 보내는 묶음 키
  normalizedName: string;
  status: SuggestionStatus;
  count: number;
  // 최근 순
  memos: string[];
  firstSuggestedAt: string;
  lastSuggestedAt: string;
}

// 백엔드 SuggestionRegionGroupResponse 와 같다.
export interface SuggestionRegionGroup {
  regionCode: string;
  regionName: string;
  count: number;
  stores: SuggestionStoreGroup[];
}

export interface SuggestionStatusChangeRequest {
  regionCode: string;
  normalizedName: string;
  fromStatus: SuggestionStatus;
  toStatus: SuggestionStatus;
}

// 오픈 동네와 게시 중 전단 수 (백엔드 OpenRegionResponse)
export interface OpenRegion {
  code: string;
  sido: string;
  sigungu: string | null;
  dong: string;
  liveLeafletCount: number;
}

// 동 찾기 결과 (백엔드 RegionSearchItemResponse)
export interface RegionSearchItem {
  code: string;
  sido: string;
  sigungu: string | null;
  dong: string;
  open: boolean;
}

// 숨긴 업종 포함 (백엔드 AdminCategoryResponse)
export interface AdminCategory {
  id: number;
  code: string;
  name: string;
  active: boolean;
  sortOrder: number;
  liveLeafletCount: number;
}

// 백엔드 AdminDashboardResponse. 이벤트·새 가게는 최근 7일, 심사 지표는 최근 30일.
export interface AdminDashboard {
  pendingReviewCount: number;
  issueLeafletCount: number;
  suggestionStoreCount: number;
  liveLeafletCount: number;
  newStoreCount: number;
  viewCount: number;
  saveCount: number;
  callCount: number;
  directionsCount: number;
  shareCount: number;
  reviewCount: number;
  // 심사가 없으면 null
  averageReviewMinutes: number | null;
  rejectRate: number | null;
  regions: OpenRegion[];
}
