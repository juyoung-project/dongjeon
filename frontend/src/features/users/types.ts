// 백엔드 UserRole 과 같다.
export type UserRole = "USER" | "MERCHANT" | "ADMIN";

export const USER_ROLE_LABELS: Record<UserRole, string> = {
  USER: "일반",
  MERCHANT: "사장님",
  ADMIN: "관리자",
};

export interface UserMe {
  id: number;
  name: string;
  email: string | null;
  role: UserRole;
}
