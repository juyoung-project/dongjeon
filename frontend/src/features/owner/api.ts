import { client, unwrap } from "@/api/client";
import { isApiError } from "@/api/errors";
import type {
  LeafletCreateRequest,
  LeafletUpdateRequest,
  MyLeafletDetail,
  OwnerLeaflet,
  OwnerWeeklyStats,
  StoreCreateRequest,
  StoreDetail,
  StoreUpdateRequest,
} from "@/features/owner/types";

// 일반 회원이 가게를 등록하면 서버가 역할을 사장님으로 바꾼다. 등록한 가게 id 를 돌려준다.
export async function createStore(body: StoreCreateRequest): Promise<number> {
  return unwrap(client.post("/stores", body));
}

export async function getMyStore(): Promise<StoreDetail> {
  return unwrap(client.get("/stores/me"));
}

// 가게가 없는 관리자 계정은 가게 없음(null)으로 다룬다.
export async function getMyStoreOrNull(): Promise<StoreDetail | null> {
  try {
    return await getMyStore();
  } catch (e) {
    if (isApiError(e) && e.code === "S404") return null;
    throw e;
  }
}

export async function updateMyStore(body: StoreUpdateRequest): Promise<void> {
  await client.patch("/stores/me", body);
}

export async function getMyWeeklyStats(): Promise<OwnerWeeklyStats> {
  return unwrap(client.get("/stores/me/stats/weekly"));
}

const LEAFLETS_PATH = "/stores/me/leaflets";

// 입력값은 data 파트(JSON), 사진은 images 파트로 보낸다. 사진 순서가 서버가 보는 순번(newFileIndex)이다.
function toMultipart(body: object, images: File[]): FormData {
  const form = new FormData();
  form.append("data", new Blob([JSON.stringify(body)], { type: "application/json" }));
  images.forEach((image) => form.append("images", image));
  return form;
}

// 새 전단의 사진은 images 순서대로 저장된다. 새 전단 id 를 돌려준다.
export async function createLeaflet(body: LeafletCreateRequest, images: File[]): Promise<number> {
  return unwrap(client.post(LEAFLETS_PATH, toMultipart(body, images)));
}

export async function getMyLeafletList(): Promise<OwnerLeaflet[]> {
  return unwrap(client.get(LEAFLETS_PATH));
}

export async function getMyLeaflet(leafletId: number): Promise<MyLeafletDetail> {
  return unwrap(client.get(`${LEAFLETS_PATH}/${leafletId}`));
}

export async function updateLeaflet(
  leafletId: number,
  body: LeafletUpdateRequest,
  newImages: File[],
): Promise<void> {
  await client.put(`${LEAFLETS_PATH}/${leafletId}`, toMultipart(body, newImages));
}

export async function requestReview(leafletId: number): Promise<void> {
  await client.post(`${LEAFLETS_PATH}/${leafletId}/review-request`);
}

export async function cancelReview(leafletId: number): Promise<void> {
  await client.post(`${LEAFLETS_PATH}/${leafletId}/review-cancel`);
}

export async function hideLeaflet(leafletId: number): Promise<void> {
  await client.post(`${LEAFLETS_PATH}/${leafletId}/hide`);
}

export async function deleteLeaflet(leafletId: number): Promise<void> {
  await client.delete(`${LEAFLETS_PATH}/${leafletId}`);
}

// endDate 는 yyyy-MM-dd
export async function extendLeaflet(leafletId: number, endDate: string): Promise<void> {
  await client.post(`${LEAFLETS_PATH}/${leafletId}/extend`, { endDate });
}

// 복사본을 새로 만들고 그 id 를 돌려준다.
export async function repostLeaflet(leafletId: number): Promise<number> {
  return unwrap(client.post(`${LEAFLETS_PATH}/${leafletId}/repost`));
}
