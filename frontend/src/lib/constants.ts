export const ROUTES = {
  // 전단 보기는 로그인 없이 연다(기획서 7.1). 저장 등 개인 기능만 로그인을 요구한다.
  home: "/",
  login: "/login",
  signup: "/signup",
  // 소셜 로그인 후 백엔드가 토큰을 fragment 로 붙여 돌려보내는 주소. 백엔드 OAuth2LoginSuccessHandler 와 같아야 한다.
  oauthCallback: "/oauth/callback",
  owner: "/owner",
  ownerLeafletNew: "/owner/leaflets/new",
  ownerStore: "/owner/store",
  ownerStoreNew: "/owner/store/new",
  admin: "/admin",
  adminReviews: "/admin/reviews",
} as const;

export const SESSION_EXPIRED_EVENT = "dongjeon:session-expired";
