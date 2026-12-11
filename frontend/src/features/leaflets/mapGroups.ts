import type { LeafletCardItem } from "@/features/leaflets/types";

// 지도 핀 하나. 같은 가게 전단은 한 핀에 묶는다.
export interface StorePin {
  storeId: number;
  storeName: string;
  latitude: number;
  longitude: number;
  leaflets: LeafletCardItem[];
}

// 목록 순서를 그대로 지킨다. 좌표가 없는 가게의 전단은 핀에서 빼고 개수만 센다.
export function groupLeafletsByStore(leaflets: LeafletCardItem[]): {
  pins: StorePin[];
  missingCount: number;
} {
  const pins = new Map<number, StorePin>();
  let missingCount = 0;
  for (const leaflet of leaflets) {
    if (leaflet.latitude === null || leaflet.longitude === null) {
      missingCount += 1;
      continue;
    }
    const pin = pins.get(leaflet.storeId);
    if (pin) {
      pin.leaflets.push(leaflet);
    } else {
      pins.set(leaflet.storeId, {
        storeId: leaflet.storeId,
        storeName: leaflet.storeName,
        latitude: leaflet.latitude,
        longitude: leaflet.longitude,
        leaflets: [leaflet],
      });
    }
  }
  return { pins: [...pins.values()], missingCount };
}
