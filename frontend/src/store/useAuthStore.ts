import { create } from "zustand";
import { createJSONStorage, persist } from "zustand/middleware";
import type { UserRole } from "@/features/users/types";

interface AuthState {
  token: string | null;
  name: string | null;
  role: UserRole | null;

  setSession: (args: { token: string; name: string; role: UserRole }) => void;
  clearSession: () => void;
  // 서버가 연장해 준 토큰으로 바꾼다. 이름·역할은 그대로다.
  renewToken: (token: string) => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      name: null,
      role: null,

      setSession: ({ token, name, role }) => set({ token, name, role }),

      renewToken: (token) => set((state) => (state.token ? { token } : {})),

      clearSession: () => set({ token: null, name: null, role: null }),
    }),
    {
      name: "dongjeon-auth",
      storage: createJSONStorage(() => sessionStorage),
    },
  ),
);
