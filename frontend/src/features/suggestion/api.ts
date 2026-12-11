import { client, unwrap } from "@/api/client";
import { getDeviceId } from "@/lib/deviceId";
import type { StoreSuggestionCreateRequest } from "@/features/suggestion/types";

// 로그인 없이도 남길 수 있다. 같은 기기는 하루 5건까지 받는다(429).
export async function createStoreSuggestion(request: StoreSuggestionCreateRequest): Promise<void> {
  await unwrap(
    client.post("/store-suggestions", request, { headers: { "X-Device-Id": getDeviceId() } }),
  );
}
