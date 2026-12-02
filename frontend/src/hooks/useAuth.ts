import { useAuthStore } from "@/store/useAuthStore";

export function useIsAuthenticated() {
  return useAuthStore((s) => s.token !== null);
}

export function useAuthName() {
  return useAuthStore((s) => s.name);
}

export function useAuthRole() {
  return useAuthStore((s) => s.role);
}

// 사장님 기능의 표시 여부. 실제 차단은 서버(@MerchantOnly)가 한다.
export function useIsMerchant() {
  return useAuthStore((s) => s.role === "MERCHANT" || s.role === "ADMIN");
}

// 관리자 기능의 표시 여부. 실제 차단은 서버(@AdminOnly)가 한다.
export function useIsAdmin() {
  return useAuthStore((s) => s.role === "ADMIN");
}
