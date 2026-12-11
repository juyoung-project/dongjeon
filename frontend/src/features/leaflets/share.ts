import { toast } from "sonner";
import { leafletDetailPath } from "@/lib/constants";

// 공유 링크로 연 상세는 조회 출처를 SHARE_LINK 로 남긴다.
export const SHARE_QUERY = "from=share";

export function leafletShareUrl(leafletId: number): string {
  return `${window.location.origin}${leafletDetailPath(leafletId)}?${SHARE_QUERY}`;
}

// 복사 성공 여부를 돌려준다. 결과 안내는 여기서 한다.
export async function copyLeafletLink(leafletId: number): Promise<boolean> {
  try {
    await navigator.clipboard.writeText(leafletShareUrl(leafletId));
    toast("링크를 복사했습니다.");
    return true;
  } catch {
    toast("링크를 복사하지 못했습니다.");
    return false;
  }
}

// 휴대폰은 공유 창(카톡·문자 등)을 열고, 공유 창이 없는 브라우저는 링크를 복사한다.
// 공유했거나 복사했으면 true. 사용자가 공유 창을 닫은 경우는 안내 없이 false.
export async function shareLeaflet(leafletId: number, title: string): Promise<boolean> {
  if (typeof navigator.share !== "function") return copyLeafletLink(leafletId);
  try {
    await navigator.share({ title, url: leafletShareUrl(leafletId) });
    return true;
  } catch (e) {
    if (e instanceof DOMException && e.name === "AbortError") return false;
    return copyLeafletLink(leafletId);
  }
}
