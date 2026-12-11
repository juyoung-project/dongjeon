import { client, unwrap } from "@/api/client";
import { useOwnerStore } from "@/features/owner/useOwnerStore";
import type {
  CurrentStore,
  LeafletCreateRequest,
  LeafletUpdateRequest,
  MyLeafletDetail,
  OwnerLeaflet,
  OwnerWeeklyStats,
  StoreCreateRequest,
  StoreDetail,
  StoreSummary,
  StoreUpdateRequest,
} from "@/features/owner/types";

// 첫 가게를 등록하면 서버가 역할을 사장님으로 바꾼다. 등록한 가게 id 를 돌려준다.
export async function createStore(body: StoreCreateRequest): Promise<number> {
  return unwrap(client.post("/stores", body));
}

// 등록순
export async function getMyStoreList(): Promise<StoreSummary[]> {
  return unwrap(client.get("/stores"));
}

export async function getMyStore(storeId: number): Promise<StoreDetail> {
  return unwrap(client.get(`/stores/${storeId}`));
}

// 기억한 가게가 목록에 없으면(지운 가게, 다른 계정) 가장 먼저 등록한 가게를 쓴다. 기억한 값은 바꾸지 않는다.
// 가게가 없는 관리자 계정은 null 이다.
export async function getCurrentStoreOrNull(): Promise<CurrentStore | null> {
  const stores = await getMyStoreList();
  if (stores.length === 0) return null;
  const remembered = useOwnerStore.getState().storeId;
  const current = stores.find((store) => store.id === remembered) ?? stores[0];
  return { store: await getMyStore(current.id), stores };
}

export async function updateMyStore(storeId: number, body: StoreUpdateRequest): Promise<void> {
  await client.patch(`/stores/${storeId}`, body);
}

export async function getMyWeeklyStats(storeId: number): Promise<OwnerWeeklyStats> {
  return unwrap(client.get(`/stores/${storeId}/stats/weekly`));
}

const leafletsPath = (storeId: number): string => `/stores/${storeId}/leaflets`;

// 입력값은 data 파트(JSON), 사진은 images 파트로 보낸다. 사진 순서가 서버가 보는 순번(newFileIndex)이다.
function toMultipart(body: object, images: File[]): FormData {
  const form = new FormData();
  form.append("data", new Blob([JSON.stringify(body)], { type: "application/json" }));
  images.forEach((image) => form.append("images", image));
  return form;
}

// 새 전단의 사진은 images 순서대로 저장된다. 새 전단 id 를 돌려준다.
export async function createLeaflet(
  storeId: number,
  body: LeafletCreateRequest,
  images: File[],
): Promise<number> {
  return unwrap(client.post(leafletsPath(storeId), toMultipart(body, images)));
}

export async function getMyLeafletList(storeId: number): Promise<OwnerLeaflet[]> {
  return unwrap(client.get(leafletsPath(storeId)));
}

export async function getMyLeaflet(storeId: number, leafletId: number): Promise<MyLeafletDetail> {
  return unwrap(client.get(`${leafletsPath(storeId)}/${leafletId}`));
}

export async function updateLeaflet(
  storeId: number,
  leafletId: number,
  body: LeafletUpdateRequest,
  newImages: File[],
): Promise<void> {
  await client.put(`${leafletsPath(storeId)}/${leafletId}`, toMultipart(body, newImages));
}

export async function requestReview(storeId: number, leafletId: number): Promise<void> {
  await client.post(`${leafletsPath(storeId)}/${leafletId}/review-request`);
}

export async function cancelReview(storeId: number, leafletId: number): Promise<void> {
  await client.post(`${leafletsPath(storeId)}/${leafletId}/review-cancel`);
}

export async function hideLeaflet(storeId: number, leafletId: number): Promise<void> {
  await client.post(`${leafletsPath(storeId)}/${leafletId}/hide`);
}

export async function deleteLeaflet(storeId: number, leafletId: number): Promise<void> {
  await client.delete(`${leafletsPath(storeId)}/${leafletId}`);
}

// endDate 는 yyyy-MM-dd
export async function extendLeaflet(
  storeId: number,
  leafletId: number,
  endDate: string,
): Promise<void> {
  await client.post(`${leafletsPath(storeId)}/${leafletId}/extend`, { endDate });
}

// 복사본을 새로 만들고 그 id 를 돌려준다.
export async function repostLeaflet(storeId: number, leafletId: number): Promise<number> {
  return unwrap(client.post(`${leafletsPath(storeId)}/${leafletId}/repost`));
}
