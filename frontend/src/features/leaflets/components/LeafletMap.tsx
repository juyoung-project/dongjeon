import { useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { Loader2 } from "lucide-react";
import { LeafletRail } from "@/features/leaflets/components/LeafletRail";
import { loadKakaoMaps } from "@/features/leaflets/kakaoMapSdk";
import { groupLeafletsByStore } from "@/features/leaflets/mapGroups";
import type { LeafletCardItem } from "@/features/leaflets/types";
import { cn } from "@/lib/utils";

interface LeafletMapProps {
  leaflets: LeafletCardItem[];
  renderCard: (leaflet: LeafletCardItem) => ReactNode;
  onShowList: () => void;
}

// 핀이 하나일 때 쓰는 확대 단계. 숫자가 작을수록 가깝다.
const SINGLE_PIN_LEVEL = 3;

const PIN_CLASS =
  "flex min-h-9 cursor-pointer items-center gap-1 rounded-full border-2 border-foreground px-3 text-sm font-bold whitespace-nowrap text-foreground shadow-md";
const PIN_IDLE_CLASS = "bg-background";
const PIN_SELECTED_CLASS = "bg-brand";

// 가게마다 핀을 하나 찍고, 핀을 누르면 그 가게 전단을 지도 아래 줄에 보인다.
export function LeafletMap({ leaflets, renderCard, onShowList }: LeafletMapProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<KakaoMap | null>(null);
  const pinElements = useRef(new Map<number, HTMLButtonElement>());
  const [maps, setMaps] = useState<KakaoMaps | null>(null);
  const [failed, setFailed] = useState(false);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const { pins, missingCount } = useMemo(() => groupLeafletsByStore(leaflets), [leaflets]);

  useEffect(() => {
    let ignore = false;
    loadKakaoMaps()
      .then((loaded) => {
        if (!ignore) setMaps(loaded);
      })
      .catch(() => {
        if (!ignore) setFailed(true);
      });
    return () => {
      ignore = true;
    };
  }, []);

  // 핀 목록이 바뀔 때마다 핀을 다시 찍고 모든 핀이 보이게 범위를 맞춘다.
  useEffect(() => {
    const container = containerRef.current;
    if (!maps || !container || pins.length === 0) return;
    const positions = pins.map((pin) => new maps.LatLng(pin.latitude, pin.longitude));
    const map =
      mapRef.current ?? new maps.Map(container, { center: positions[0], level: SINGLE_PIN_LEVEL });
    mapRef.current = map;

    const elements = pinElements.current;
    const overlays = pins.map((pin, index) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = cn(PIN_CLASS, PIN_IDLE_CLASS);
      button.textContent =
        pin.leaflets.length > 1 ? `${pin.storeName} ${pin.leaflets.length}` : pin.storeName;
      button.setAttribute("aria-label", `${pin.storeName} 전단 ${pin.leaflets.length}장`);
      button.onclick = () => setSelectedId(pin.storeId);
      elements.set(pin.storeId, button);
      return new maps.CustomOverlay({
        position: positions[index],
        content: button,
        map,
        yAnchor: 1,
        clickable: true,
      });
    });

    if (positions.length === 1) {
      map.setCenter(positions[0]);
      map.setLevel(SINGLE_PIN_LEVEL);
    } else {
      const bounds = new maps.LatLngBounds();
      positions.forEach((position) => bounds.extend(position));
      map.setBounds(bounds);
    }

    return () => {
      overlays.forEach((overlay) => overlay.setMap(null));
      elements.clear();
    };
  }, [maps, pins]);

  const selected = pins.find((pin) => pin.storeId === selectedId) ?? null;

  // 고른 핀만 색을 바꾸고 다른 핀 위에 둔다.
  useEffect(() => {
    pinElements.current.forEach((button, storeId) => {
      const active = storeId === selected?.storeId;
      button.className = cn(PIN_CLASS, active ? PIN_SELECTED_CLASS : PIN_IDLE_CLASS);
      button.setAttribute("aria-pressed", String(active));
      if (button.parentElement) button.parentElement.style.zIndex = active ? "1" : "0";
    });
  }, [selected, pins]);

  if (failed) {
    return (
      <div className="flex flex-col items-center gap-3 rounded-2xl border px-5 py-16 text-center">
        <p className="text-[15px] text-muted-foreground">지도를 불러오지 못했어요.</p>
        <button
          type="button"
          onClick={onShowList}
          className="min-h-11 cursor-pointer rounded-full border px-5 text-[15px] font-medium hover:bg-muted"
        >
          목록으로 보기
        </button>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="relative h-[60svh] overflow-hidden rounded-2xl border md:h-[560px]">
        <div ref={containerRef} className="size-full" />
        {(!maps || pins.length === 0) && (
          <div className="absolute inset-0 flex items-center justify-center bg-muted/60 text-[15px] text-muted-foreground">
            {!maps ? (
              <Loader2 aria-label="불러오는 중" className="size-6 animate-spin" />
            ) : (
              "위치가 있는 전단이 없어요"
            )}
          </div>
        )}
      </div>
      {missingCount > 0 && (
        <p className="text-sm text-muted-foreground">
          위치가 없는 전단 {missingCount}개는 목록에서 볼 수 있어요.
        </p>
      )}
      {selected && (
        <LeafletRail title={selected.storeName} description={`전단 ${selected.leaflets.length}장`}>
          {selected.leaflets.map(renderCard)}
        </LeafletRail>
      )}
    </div>
  );
}
