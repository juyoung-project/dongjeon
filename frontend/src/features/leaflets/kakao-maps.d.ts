// 카카오 지도 JavaScript SDK 가 window.kakao.maps 에 올리는 것 중 이 앱이 쓰는 것만 선언한다.
interface KakaoLatLng {
  getLat(): number;
  getLng(): number;
}

interface KakaoLatLngBounds {
  extend(latlng: KakaoLatLng): void;
}

interface KakaoMap {
  setCenter(latlng: KakaoLatLng): void;
  setLevel(level: number): void;
  setBounds(bounds: KakaoLatLngBounds): void;
  relayout(): void;
}

interface KakaoCustomOverlayOptions {
  position: KakaoLatLng;
  content: HTMLElement;
  map?: KakaoMap;
  // 0 이면 content 위쪽, 1 이면 아래쪽이 position 에 닿는다.
  yAnchor?: number;
  clickable?: boolean;
  zIndex?: number;
}

interface KakaoCustomOverlay {
  setMap(map: KakaoMap | null): void;
  setZIndex(zIndex: number): void;
}

interface KakaoMaps {
  load(callback: () => void): void;
  Map: new (container: HTMLElement, options: { center: KakaoLatLng; level: number }) => KakaoMap;
  LatLng: new (latitude: number, longitude: number) => KakaoLatLng;
  LatLngBounds: new () => KakaoLatLngBounds;
  CustomOverlay: new (options: KakaoCustomOverlayOptions) => KakaoCustomOverlay;
}

interface KakaoNamespace {
  maps?: KakaoMaps;
}
