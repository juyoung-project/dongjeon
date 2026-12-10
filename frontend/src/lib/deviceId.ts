const STORAGE_KEY = "dongjeon-device-id";
const UUID_FORMAT = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

// 이벤트 기록과 저장 요청이 같은 기기를 가리키도록 브라우저마다 UUID 하나를 둔다. 저장소를 비우거나 값이 UUID 형식이 아니면 새 기기가 된다.
export function getDeviceId(): string {
  const stored = localStorage.getItem(STORAGE_KEY);
  if (stored && UUID_FORMAT.test(stored)) return stored;
  const created = crypto.randomUUID();
  localStorage.setItem(STORAGE_KEY, created);
  return created;
}
