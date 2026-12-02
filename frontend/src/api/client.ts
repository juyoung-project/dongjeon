import axios, { AxiosError } from "axios";
import { useAuthStore } from "@/store/useAuthStore";
import { SESSION_EXPIRED_EVENT } from "@/lib/constants";
import type { ApiResponseBody } from "@/types/api";
import type { ApiError } from "@/api/errors";

export const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
});

client.interceptors.request.use((config) => {
  const token = useAuthStore.getState().token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// 서버가 쓰는 동안 로그인을 연장하며 새 토큰을 보낸다(백엔드 JwtAuthFilter.RENEWED_TOKEN_HEADER).
const RENEWED_TOKEN_HEADER = "x-renewed-token";

client.interceptors.response.use(
  (response) => {
    const renewed = response.headers[RENEWED_TOKEN_HEADER];
    if (typeof renewed === "string" && renewed) {
      useAuthStore.getState().renewToken(renewed);
    }
    return response;
  },
  async (error: AxiosError<ApiResponseBody<unknown> | Blob>) => {
    const status = error.response?.status ?? 0;
    // 파일 내려받기 요청은 오류 본문도 Blob 으로 오므로 JSON 으로 풀어 메시지를 읽는다.
    const raw = error.response?.data;
    let body: ApiResponseBody<unknown> | undefined;
    if (raw instanceof Blob) {
      try {
        body = JSON.parse(await raw.text()) as ApiResponseBody<unknown>;
      } catch {
        body = undefined;
      }
    } else {
      body = raw;
    }
    const code = body?.code;
    const message = body?.message ?? "네트워크 오류가 발생했습니다.";

    if (status === 401) {
      useAuthStore.getState().clearSession();
      window.dispatchEvent(new CustomEvent(SESSION_EXPIRED_EVENT));
    }

    const apiError: ApiError = { status, code, message };
    return Promise.reject(apiError);
  },
);

export async function unwrap<T>(promise: Promise<{ data: ApiResponseBody<T> }>): Promise<T> {
  const response = await promise;
  return response.data.data as T;
}
