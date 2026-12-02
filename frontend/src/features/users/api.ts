import { client, unwrap } from "@/api/client";
import type { UserMe } from "@/features/users/types";

// token 을 주면 저장된 세션 대신 그 토큰으로 요청한다. 소셜 로그인 직후 세션을 만들기 전에 쓴다.
export async function getMe(token?: string): Promise<UserMe> {
  return unwrap(
    client.get("/users/me", token ? { headers: { Authorization: `Bearer ${token}` } } : undefined),
  );
}
