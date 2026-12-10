import { toFileUrl } from "@/lib/fileUrl";

// 서버 제한(전단당 사진 5장, 노출 동네 4곳)과 같다.
export const MAX_LEAFLET_IMAGES = 5;
export const MAX_LEAFLET_REGIONS = 4;

// existing 은 서버에 있는 사진, new 는 이번에 고른 사진(줄인 JPEG)이다.
export type PickedImage =
  { kind: "existing"; id: number; url: string } | { kind: "new"; file: File; previewUrl: string };

export function imageSrc(image: PickedImage): string {
  return image.kind === "existing" ? toFileUrl(image.url) : image.previewUrl;
}
