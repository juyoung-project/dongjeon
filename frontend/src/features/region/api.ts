import { client, unwrap } from "@/api/client";
import type { Region } from "@/features/region/regions";

export async function getServiceRegions(): Promise<Region[]> {
  return unwrap(client.get("/regions"));
}
