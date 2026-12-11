// store_suggestions.status
export type SuggestionStatus = "RECEIVED" | "CONTACTED" | "REGISTERED" | "DISMISSED";

export const SUGGESTION_STATUS_LABELS: Record<SuggestionStatus, string> = {
  RECEIVED: "받음",
  CONTACTED: "연락함",
  REGISTERED: "등록됨",
  DISMISSED: "제외",
};

export interface StoreSuggestionCreateRequest {
  regionCode: string;
  storeName: string;
  memo: string | null;
}
