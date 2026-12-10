// 카카오 지도 URL 스킴. 앱 키 없이 열린다(JavaScript SDK 에만 키가 필요하다).
function kakaoLink(kind: "map" | "to", name: string, lat: number, lng: number): string {
  return `https://map.kakao.com/link/${kind}/${encodeURIComponent(name)},${lat},${lng}`;
}

export function kakaoMapUrl(name: string, lat: number, lng: number): string {
  return kakaoLink("map", name, lat, lng);
}

export function kakaoDirectionsUrl(name: string, lat: number, lng: number): string {
  return kakaoLink("to", name, lat, lng);
}
