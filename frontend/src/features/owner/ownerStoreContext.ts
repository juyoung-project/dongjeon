import { useOutletContext } from "react-router-dom";
import type { CurrentStore, StoreDetail } from "@/features/owner/types";

// OwnerStoreOutlet 이 사장님 센터에 들어올 때 한 번 불러온 지금 가게. 가게가 없는 관리자 계정은 current 가 null 이다.
export interface OwnerStoreContext {
  current: CurrentStore | null;
  // 가게 정보를 고친 뒤 머리글과 화면에 반영한다.
  changeStore: (store: StoreDetail) => void;
}

export function useOwnerStoreContext(): OwnerStoreContext {
  return useOutletContext<OwnerStoreContext>();
}
