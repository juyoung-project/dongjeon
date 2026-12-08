import { useCallback, useEffect } from "react";

// 카카오 이용 조건: 스크립트를 고치거나 창 하단 로고를 가리지 않는다.
const SCRIPT_URL = "https://t1.kakaocdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js";

export interface PostcodeAddress {
  zipCode: string;
  roadAddress: string;
  jibunAddress: string;
}

let loading: Promise<void> | null = null;

function loadScript(): Promise<void> {
  if (window.kakao?.Postcode) return Promise.resolve();
  if (!loading) {
    loading = new Promise<void>((resolve, reject) => {
      const script = document.createElement("script");
      script.src = SCRIPT_URL;
      script.async = true;
      script.onload = () => resolve();
      script.onerror = () => {
        // 다음 시도에서 다시 받도록 실패한 태그와 진행 상태를 지운다.
        script.remove();
        loading = null;
        reject(new Error("Failed to load Kakao postcode script"));
      };
      document.head.appendChild(script);
    });
  }
  return loading;
}

function openPostcode(onSelect: (address: PostcodeAddress) => void) {
  const Postcode = window.kakao?.Postcode;
  if (!Postcode) throw new Error("Kakao postcode is not available");
  new Postcode({
    oncomplete: (data) =>
      onSelect({
        zipCode: data.zonecode,
        roadAddress: data.roadAddress,
        jibunAddress: data.jibunAddress || data.autoJibunAddress,
      }),
  }).open();
}

// 화면이 열릴 때 스크립트를 미리 받는다. 클릭 뒤에 받으면 브라우저가 팝업을 막을 수 있다.
export function useKakaoPostcode() {
  useEffect(() => {
    loadScript().catch(() => {
      // 실패는 open 을 부를 때 다시 받으면서 알린다.
    });
  }, []);

  // 스크립트를 받지 못하면 거부된 Promise 를 돌려준다.
  const open = useCallback(async (onSelect: (address: PostcodeAddress) => void) => {
    if (!window.kakao?.Postcode) await loadScript();
    openPostcode(onSelect);
  }, []);

  return { open };
}
