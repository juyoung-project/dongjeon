import { client, unwrap } from "@/api/client";
import type { SignInRequest, SignInResponse, SignUpRequest } from "@/features/auth/types";

export async function signUp(body: SignUpRequest): Promise<void> {
  await client.post("/auth/sign-up", body);
}

export async function signIn(body: SignInRequest): Promise<SignInResponse> {
  return unwrap(client.post("/auth/sign-in", body));
}
