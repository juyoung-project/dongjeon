// 서버가 내려 주는 파일 경로(/files/...)를 API 서버 기준 전체 주소로 바꾼다. VITE_API_BASE_URL 이 상대 경로여도 동작한다.
export function toFileUrl(path: string): string {
  return new URL(path, new URL(import.meta.env.VITE_API_BASE_URL, window.location.origin)).href;
}
