import { Button } from "@/components/ui/button";

// 카카오 인증은 백엔드(Spring Security OAuth2)가 시작한다. API 주소와 같은 서버의 /oauth2/authorization/kakao 로 이동한다.
const KAKAO_LOGIN_URL = `${new URL(import.meta.env.VITE_API_BASE_URL).origin}/oauth2/authorization/kakao`;

export function KakaoLoginButton() {
  return (
    <Button
      type="button"
      variant="outline"
      className="w-full"
      onClick={() => window.location.assign(KAKAO_LOGIN_URL)}
    >
      카카오로 시작하기
    </Button>
  );
}
