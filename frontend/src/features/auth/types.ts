import type { UserRole } from "@/features/users/types";

export interface SignUpRequest {
  email: string;
  password: string;
  name: string;
}

export interface SignInRequest {
  email: string;
  password: string;
}

export interface SignInResponse {
  token: string;
  name: string;
  role: UserRole;
}
