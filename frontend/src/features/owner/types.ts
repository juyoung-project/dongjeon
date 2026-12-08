import type { LeafletPhase, RejectReason } from "@/features/leaflets/types";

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
  status: StoreStatus;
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
  // 마지막 심사 요청 일시. 한 번도 요청하지 않았으면 null.
  requestedAt: string | null;
  // 반려됐을 때만 값이 있다.
  rejectReason: RejectReason | null;
  rejectMemo: string | null;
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

export interface LeafletCreateRequest {
  categoryId: number;
  title: string;
  summary: string;
  description: string | null;
  linkUrl: string | null;
  startAt: string;
  endAt: string;
  radiusM: number;
  image: File | null;
  // false 면 임시 저장(DRAFT), true 면 심사 요청(PENDING)
  requestReview: boolean;
}
