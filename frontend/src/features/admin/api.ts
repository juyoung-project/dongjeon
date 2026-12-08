// 백엔드 심사 API 가 생기기 전까지 임시 데이터(src/mocks)로 답한다. API 가 생기면 함수 본문만 client 호출로 바꾼다.
import { reviewQueue } from "@/mocks/db";
import type { RejectRequest, ReviewQueueItem } from "@/features/admin/types";

// 먼저 요청한 것부터
export async function getReviewQueue(): Promise<ReviewQueueItem[]> {
  return [...reviewQueue]
    .sort((a, b) => a.requestedAt.localeCompare(b.requestedAt))
    .map((item) => ({ ...item }));
}

function removeFromQueue(reviewId: number) {
  const index = reviewQueue.findIndex((item) => item.reviewId === reviewId);
  if (index >= 0) reviewQueue.splice(index, 1);
}

export async function approveReview(reviewId: number): Promise<void> {
  removeFromQueue(reviewId);
}

// 사유는 사장님 화면에 그대로 보인다.
export async function rejectReview(reviewId: number, request: RejectRequest): Promise<void> {
  void request;
  removeFromQueue(reviewId);
}
