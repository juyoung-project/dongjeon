import { create } from "zustand";
import { persist } from "zustand/middleware";

interface OwnerStoreState {
  // 사장님이 마지막으로 고른 가게. 이 기기에만 저장한다. 없거나 목록에 없으면 가장 먼저 등록한 가게를 쓴다.
  storeId: number | null;
  chooseStore: (storeId: number) => void;
}

export const useOwnerStore = create<OwnerStoreState>()(
  persist(
    (set) => ({
      storeId: null,
      chooseStore: (storeId) => set({ storeId }),
    }),
    { name: "dongjeon-owner-store", partialize: ({ storeId }) => ({ storeId }) },
  ),
);
