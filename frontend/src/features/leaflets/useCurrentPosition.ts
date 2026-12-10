import { useCallback, useRef, useState } from "react";

export interface Position {
  lat: number;
  lng: number;
}

const GEOLOCATION_OPTIONS: PositionOptions = { timeout: 10_000, maximumAge: 5 * 60 * 1000 };

// 좌표는 메모리에만 둔다. 이미 얻었으면 다시 묻지 않는다.
export function useCurrentPosition() {
  const [position, setPosition] = useState<Position | null>(null);
  const positionRef = useRef<Position | null>(null);
  const pendingRef = useRef<Promise<Position | null> | null>(null);

  const request = useCallback((): Promise<Position | null> => {
    if (positionRef.current) return Promise.resolve(positionRef.current);
    if (pendingRef.current) return pendingRef.current;
    if (!("geolocation" in navigator)) return Promise.resolve(null);

    const pending = new Promise<Position | null>((resolve) => {
      navigator.geolocation.getCurrentPosition(
        (result) => {
          const next = { lat: result.coords.latitude, lng: result.coords.longitude };
          positionRef.current = next;
          setPosition(next);
          resolve(next);
        },
        () => resolve(null),
        GEOLOCATION_OPTIONS,
      );
    }).finally(() => {
      pendingRef.current = null;
    });
    pendingRef.current = pending;
    return pending;
  }, []);

  return { position, request };
}
