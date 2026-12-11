import { client, unwrap } from "@/api/client";
import type { Region } from "@/features/region/regions";

export async function getServiceRegions(): Promise<Region[]> {
  return unwrap(client.get("/regions"));
}

// 오픈 동네. 사장님 노출 동네 고르기와 홈 빈 화면의 준비 중 표시에 쓴다.
export async function getOpenRegionList(): Promise<Region[]> {
  return unwrap(client.get("/regions/open"));
}
