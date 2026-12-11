import type { IssueReason, LeafletPhase, RejectReason } from "@/features/leaflets/types";

// 백엔드 StoreStatus 와 같다.
export type StoreStatus = "ACTIVE" | "INACTIVE";

// 백엔드 StoreResponse 와 같다.
export interface StoreDetail {
  id: number;
  name: string;
  businessNo: string;
  ceoName: string;
  phone: string;
  businessHours: string | null;
  zipCode: string;
  roadAddress: string;
  jibunAddress: string | null;
  addressDetail: string | null;
  regionCode: string | null;
  status: StoreStatus;
}

// 백엔드 StoreSummaryResponse 와 같다. 가게 바꾸기 목록용
export interface StoreSummary {
  id: number;
  name: string;
  status: StoreStatus;
  regionCode: string | null;
}

// 지금 고른 가게와 내 가게 전체
export interface CurrentStore {
  store: StoreDetail;
  stores: StoreSummary[];
}

// 좌표는 보내지 않는다. 서버가 roadAddress 로 계산한다.
export interface StoreCreateRequest {
  name: string;
  businessNo: string;
  ceoName: string;
  phone: string;
  businessHours: string | null;
  zipCode: string;
  roadAddress: string;
  jibunAddress: string | null;
  addressDetail: string | null;
}

// 사업자등록번호와 대표자명은 수정하지 않는다.
export type StoreUpdateRequest = Omit<StoreCreateRequest, "businessNo" | "ceoName">;

export interface OwnerLeaflet {
  id: number;
  categoryCode: string;
  title: string;
  summary: string;
  phase: LeafletPhase;
  startAt: string;
  endAt: string;
  viewCount: number;
  saveCount: number;
  // 첫 번째 사진 주소(/files/... 경로). 사진이 없으면 null.
  coverImageUrl: string | null;
  // 마지막 심사 요청 일시. 한 번도 요청하지 않았으면 null.
  requestedAt: string | null;
  // 반려됐을 때만 값이 있다.
  rejectReason: RejectReason | null;
  rejectMemo: string | null;
  // 신고로 내려진 전단의 신고 사유. 그 밖에는 빈 배열.
  hiddenReasons: IssueReason[];
}

export interface DailyViews {
  // 요일 (월, 화 ...)
  label: string;
  views: number;
}

// 최근 7일과 그 전 7일 비교
export interface OwnerWeeklyStats {
  views: number;
  saves: number;
  // 전화 + 길찾기
  contacts: number;
  previousViews: number;
  previousSaves: number;
  previousContacts: number;
  daily: DailyViews[];
}

// 작성·수정이 함께 쓰는 입력. 날짜는 yyyy-MM-dd 이고 시각은 서버가 붙인다.
export interface LeafletSaveFields {
  categoryId: number;
  title: string;
  summary: string;
  description: string | null;
  linkUrl: string | null;
  startDate: string;
  endDate: string;
  regionCodes: string[];
}

export interface LeafletCreateRequest extends LeafletSaveFields {
  // false 면 임시 저장(DRAFT), true 면 심사 요청(PENDING)
  requestReview: boolean;
}

// 백엔드 LeafletImageResponse 와 같다. url 은 /files/... 경로라 toFileUrl 로 바꿔 쓴다.
export interface LeafletImage {
  id: number;
  url: string;
  sortOrder: number;
}

// 백엔드 MyLeafletDetailResponse 와 같다.
export interface MyLeafletDetail {
  id: number;
  categoryId: number;
  title: string;
  summary: string;
  description: string | null;
  linkUrl: string | null;
  startDate: string;
  endDate: string;
  regionCodes: string[];
  images: LeafletImage[];
  phase: LeafletPhase;
  rejectReason: RejectReason | null;
  rejectMemo: string | null;
}

// 기존 사진은 attachmentId, 새 사진은 함께 보내는 images 파트의 순번(newFileIndex)으로 가리킨다.
export type LeafletImageSlot = { attachmentId: number } | { newFileIndex: number };

// images 는 화면 순서대로의 사진 목록이다. 목록에 없는 기존 사진은 삭제된다.
export interface LeafletUpdateRequest extends LeafletSaveFields {
  images: LeafletImageSlot[];
}
