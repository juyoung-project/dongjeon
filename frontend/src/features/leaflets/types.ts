// 서버 일시는 LocalDateTime 문자열(yyyy-MM-ddTHH:mm:ss)이다.

// categories 테이블
export interface Category {
  id: number;
  code: string;
  name: string;
}

// 이웃에게 보이는 전단 카드 한 장
export interface LeafletCardItem {
  id: number;
  categoryCode: string;
  title: string;
  // 카드에 크게 보이는 한 줄 (leaflets.summary)
  summary: string;
  storeName: string;
  startAt: string;
  endAt: string;
  // 대표 사진 경로(/files/...). 사진이 없으면 null
  coverImageUrl: string | null;
  // 현재 위치에서 가게까지 거리(m). 위치를 보내지 않았으면 null
  distanceM: number | null;
  saved: boolean;
}

// 저장 목록 한 줄. visible 이 false 면 게시 중이 아니라 상세로 열 수 없다.
export interface SavedLeaflet {
  leaflet: LeafletCardItem;
  phase: LeafletPhase;
  visible: boolean;
}

// 전단 상세. 가게 좌표가 없는 가게는 지도·길찾기를 쓸 수 없다.
export interface LeafletDetail {
  id: number;
  categoryCode: string;
  categoryName: string;
  title: string;
  summary: string;
  description: string | null;
  linkUrl: string | null;
  startAt: string;
  endAt: string;
  imageUrls: string[];
  distanceM: number | null;
  saved: boolean;
  saveCount: number;
  storeName: string;
  storePhone: string | null;
  storeAddress: string;
  businessHours: string | null;
  latitude: number | null;
  longitude: number | null;
}

export type LeafletSort = "DUE" | "NEAR";

export type LeafletEventType = "VIEW" | "CALL" | "DIRECTIONS" | "URL_CLICK";

// 상세를 연 화면. 주소로 바로 열면 null 로 보낸다.
export type LeafletEventSource = "HOME" | "CATEGORY" | "SEARCH" | "SAVED";

// 카드에서 상세로 넘기는 라우터 state
export interface LeafletDetailLocationState {
  source: LeafletEventSource;
  distanceM: number | null;
}

// 화면에 보이는 전단 단계. 예약/게시 중/마감은 서버가 status 와 start_at, end_at 으로 계산해 내려준다.
export type LeafletPhase =
  "DRAFT" | "PENDING" | "REJECTED" | "SCHEDULED" | "LIVE" | "EXPIRED" | "HIDDEN";

export const LEAFLET_PHASE_LABELS: Record<LeafletPhase, string> = {
  DRAFT: "작성 중",
  PENDING: "심사 중",
  REJECTED: "반려됨",
  SCHEDULED: "예약",
  LIVE: "게시 중",
  EXPIRED: "마감",
  HIDDEN: "내림",
};

// leaflet_reviews.reject_reason_code
export type RejectReason =
  "PERIOD_MISSING" | "BLURRY_IMAGE" | "MISMATCH" | "EXAGGERATED" | "WRONG_CATEGORY" | "ETC";

// 사장님에게 그대로 보이는 문구다.
export const REJECT_REASON_LABELS: Record<RejectReason, string> = {
  PERIOD_MISSING: "기간이 안 보여요",
  BLURRY_IMAGE: "사진이 흐려요",
  MISMATCH: "혜택 내용이 달라요",
  EXAGGERATED: "과장된 표현",
  WRONG_CATEGORY: "업종이 맞지 않아요",
  ETC: "기타",
};
