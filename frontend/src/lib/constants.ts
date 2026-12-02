export const ROUTES = {
  login: "/login",
  signup: "/signup",
  // 소셜 로그인 후 백엔드가 토큰을 fragment 로 붙여 돌려보내는 주소. 백엔드 OAuth2LoginSuccessHandler 와 같아야 한다.
  oauthCallback: "/oauth/callback",
  home: "/home",
} as const;

export const SESSION_EXPIRED_EVENT = "dongjeon:session-expired";
