// 카카오 우편번호 서비스(postcode.v2.js)가 window.kakao 에 올리는 것 중 이 앱이 쓰는 것만 선언한다.
interface KakaoPostcodeResult {
  // 5자리 우편번호
  zonecode: string;
  roadAddress: string;
  jibunAddress: string;
  // 지번 주소가 비어 있을 때 쓰는 추정 지번 주소
  autoJibunAddress: string;
}

interface KakaoPostcodeOptions {
  oncomplete: (data: KakaoPostcodeResult) => void;
}

interface KakaoPostcode {
  open(): void;
}

// 우편번호 서비스와 지도 SDK 가 같은 window.kakao 를 쓴다. 지도 쪽은 kakao-maps.d.ts 가 더한다.
interface KakaoNamespace {
  Postcode?: new (options: KakaoPostcodeOptions) => KakaoPostcode;
}

interface Window {
  kakao?: KakaoNamespace;
}
