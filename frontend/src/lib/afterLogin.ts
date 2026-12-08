import { ROUTES } from "@/lib/constants";

// 카카오 로그인은 백엔드를 거쳐 돌아오므로 router state 가 남지 않는다. 그래서 탭 단위 저장소에 둔다.
const KEY = "dongjeon:after-login";

export function rememberAfterLogin(path: string) {
  sessionStorage.setItem(KEY, path);
}

// 한 번 읽으면 지운다. 다음 로그인이 예전 경로로 가지 않게 한다.
export function takeAfterLogin(): string {
  const path = sessionStorage.getItem(KEY);
  sessionStorage.removeItem(KEY);
  return path ?? ROUTES.home;
}
