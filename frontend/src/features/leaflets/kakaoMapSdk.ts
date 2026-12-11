// 지도를 처음 켤 때만 받는다. 도메인이 카카오 개발자 콘솔의 JavaScript 키에 등록되어 있어야 지도가 뜬다.
const SDK_URL = "https://dapi.kakao.com/v2/maps/sdk.js";

export const KAKAO_JS_KEY = import.meta.env.VITE_KAKAO_JS_KEY ?? "";

let loading: Promise<KakaoMaps> | null = null;

// autoload=false 로 받은 뒤 maps.load 가 끝나야 지도 객체를 만들 수 있다.
export function loadKakaoMaps(): Promise<KakaoMaps> {
  const ready = window.kakao?.maps;
  if (ready?.LatLng) return Promise.resolve(ready);
  if (!loading) {
    loading = new Promise<KakaoMaps>((resolve, reject) => {
      const fail = () => {
        script.remove();
        loading = null;
        reject(new Error("Failed to load Kakao maps SDK"));
      };
      const script = document.createElement("script");
      script.src = `${SDK_URL}?appkey=${encodeURIComponent(KAKAO_JS_KEY)}&autoload=false`;
      script.async = true;
      script.onload = () => {
        const maps = window.kakao?.maps;
        if (!maps) {
          fail();
          return;
        }
        maps.load(() => resolve(maps));
      };
      script.onerror = fail;
      document.head.appendChild(script);
    });
  }
  return loading;
}
