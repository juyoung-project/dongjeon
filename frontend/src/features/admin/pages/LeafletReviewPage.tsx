import { useEffect, useState } from "react";
import { toast } from "sonner";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { approveReview, getReviewQueue, rejectReview } from "@/features/admin/api";
import { IssueSummary } from "@/features/admin/components/IssueSummary";
import { agoLabel } from "@/features/admin/format";
import type { ReviewQueueItem } from "@/features/admin/types";
import { getCategoryList } from "@/features/leaflets/api";
import { periodLabel } from "@/features/leaflets/format";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { REJECT_REASON_LABELS, type Category, type RejectReason } from "@/features/leaflets/types";
import { isApiError } from "@/api/errors";
import { cn } from "@/lib/utils";

const REJECT_REASONS = Object.keys(REJECT_REASON_LABELS) as RejectReason[];

const CHECKLIST = [
  "전단 사진과 입력한 혜택이 같은가요?",
  "과장되거나 부적절한 표현은 없나요?",
  "기간과 가게 위치가 맞나요?",
];

export function LeafletReviewPage() {
  const [queue, setQueue] = useState<ReviewQueueItem[] | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [reason, setReason] = useState<RejectReason | null>(null);
  const [memo, setMemo] = useState("");
  const [photoIndex, setPhotoIndex] = useState(0);
  const [doneCount, setDoneCount] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([getReviewQueue(), getCategoryList()])
      .then(([queueResult, categoryResult]) => {
        setQueue(queueResult);
        setCategories(categoryResult);
      })
      .catch(() => setError("승인 대기 목록을 불러오지 못했어요."));
  }, []);

  const current = queue?.find((item) => item.reviewId === selectedId) ?? queue?.[0];
  const photos = current?.imageUrls ?? [];
  const photo = photos[photoIndex] ?? photos[0];
  const categoryName = categories.find((c) => c.code === current?.categoryCode)?.name;

  const select = (reviewId: number) => {
    setSelectedId(reviewId);
    setReason(null);
    setMemo("");
    setPhotoIndex(0);
  };

  // 처리한 건을 빼고 바로 다음 건을 연다("승인하고 다음").
  const removeFromQueue = (item: ReviewQueueItem) => {
    const rest = (queue ?? []).filter((row) => row.reviewId !== item.reviewId);
    setQueue(rest);
    setSelectedId(rest[0]?.reviewId ?? null);
    setReason(null);
    setMemo("");
    setPhotoIndex(0);
  };

  const finish = (item: ReviewQueueItem, message: string) => {
    removeFromQueue(item);
    setDoneCount((count) => count + 1);
    toast(message);
  };

  // 이미 처리됐거나 가게가 정지된 건은 목록에서 뺀다. 끝나는 날짜가 지난 건(RPE409)은 반려해야 하므로 남긴다.
  const run = async (item: ReviewQueueItem, action: () => Promise<void>) => {
    setBusy(true);
    try {
      await action();
    } catch (e) {
      if (isApiError(e) && e.status === 409) {
        if (e.code !== "RPE409") removeFromQueue(item);
        toast(e.message);
      } else {
        toast("처리하지 못했어요. 잠시 뒤 다시 시도해 주세요.");
      }
    } finally {
      setBusy(false);
    }
  };

  const approve = (item: ReviewQueueItem) =>
    run(item, async () => {
      await approveReview(item.reviewId);
      finish(item, `승인했어요 · 「${item.title}」이 이웃에게 보이기 시작해요`);
    });

  const reject = (item: ReviewQueueItem) => {
    if (!reason) {
      toast("반려 사유를 먼저 골라 주세요.");
      return;
    }
    if (reason === "ETC" && !memo.trim()) {
      toast("기타 사유는 설명을 적어 주세요.");
      return;
    }
    return run(item, async () => {
      await rejectReview(item.reviewId, { reason, memo: memo.trim() || null });
      finish(item, `반려했어요 · 사장님에게 "${REJECT_REASON_LABELS[reason]}" 사유를 보냈어요`);
    });
  };

  return (
    <AdminLayout pendingCount={queue?.length}>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="text-[26px] font-bold">전단 승인</h1>
          <span className="text-sm text-muted-foreground">
            사장님이 올린 전단을 확인하고 승인하거나 반려해요
          </span>
        </div>
        <div className="flex gap-2.5">
          {[
            { label: "승인 대기", value: queue?.length ?? 0 },
            { label: "오늘 처리", value: doneCount },
          ].map((stat) => (
            <div key={stat.label} className="flex flex-col rounded-xl border px-4 py-2.5">
              <span className="text-xs text-muted-foreground">{stat.label}</span>
              <span className="text-xl font-bold">{stat.value}</span>
            </div>
          ))}
        </div>
      </div>

      {error && <ErrorAlert message={error} />}

      <div className="flex flex-col gap-5 lg:flex-row lg:items-start">
        <section
          aria-label="승인 대기 목록"
          className="flex flex-col gap-2 lg:w-[360px] lg:shrink-0"
        >
          {queue?.length === 0 && (
            <div className="rounded-[14px] border border-dashed border-input px-4 py-8 text-center text-sm text-muted-foreground">
              승인 대기 중인 전단이 없어요
            </div>
          )}
          {queue?.map((item) => {
            const on = item.reviewId === current?.reviewId;
            return (
              <button
                key={item.reviewId}
                type="button"
                onClick={() => select(item.reviewId)}
                aria-pressed={on}
                className={cn(
                  "flex cursor-pointer flex-col items-start gap-1 rounded-[14px] border-[1.5px] px-4 py-3.5 text-left",
                  on ? "border-brand bg-[#FFF8E6]" : "border-border bg-background",
                )}
              >
                <span className="flex w-full justify-between gap-2">
                  <span className="text-[15px] font-bold">{item.title}</span>
                  <span className="text-xs whitespace-nowrap text-muted-foreground">
                    {agoLabel(item.requestedAt)}
                  </span>
                </span>
                <span className="text-[13px] text-secondary-foreground">{item.storeName}</span>
                <span
                  className={cn(
                    "mt-0.5 rounded-md px-2 py-0.5 text-xs font-bold",
                    item.firstLeaflet
                      ? "bg-point-soft text-point-strong"
                      : "bg-muted text-secondary-foreground",
                  )}
                >
                  {item.firstLeaflet ? "첫 등록 업체" : "일반"}
                </span>
                {item.reReview && (
                  <span className="rounded-md bg-muted px-2 py-0.5 text-xs font-bold text-secondary-foreground">
                    게시 중 수정
                  </span>
                )}
                {item.issues.length > 0 && (
                  <span className="rounded-md bg-destructive-soft px-2 py-0.5 text-xs font-bold text-destructive">
                    신고 {item.issues.length}건
                  </span>
                )}
              </button>
            );
          })}
        </section>

        {current && (
          <section className="flex min-w-0 flex-1 flex-col gap-5 rounded-[18px] border p-6">
            <div className="flex flex-col gap-6 sm:flex-row">
              <div className="flex w-full max-w-[280px] flex-col gap-2 sm:w-[220px] sm:shrink-0">
                {photo ? (
                  <img
                    src={photo}
                    alt="전단 원본"
                    className="aspect-[4/5] w-full rounded-xl border object-contain"
                  />
                ) : (
                  <LeafletThumb
                    categoryCode={current.categoryCode}
                    summary={current.summary}
                    className="aspect-[4/5] w-full rounded-xl border p-5 text-[34px]"
                  />
                )}
                {photos.length > 1 && (
                  <div className="flex flex-wrap gap-1.5">
                    {photos.map((url, index) => (
                      <button
                        key={url}
                        type="button"
                        onClick={() => setPhotoIndex(index)}
                        aria-label={`사진 ${index + 1}`}
                        aria-pressed={url === photo}
                        className={cn(
                          "size-12 cursor-pointer overflow-hidden rounded-lg border-2",
                          url === photo ? "border-brand" : "border-border",
                        )}
                      >
                        <img src={url} alt="" className="size-full object-cover" />
                      </button>
                    ))}
                  </div>
                )}
              </div>
              <div className="flex flex-1 flex-col gap-3.5">
                <span className="flex flex-wrap gap-x-2.5 text-[13px] text-muted-foreground">
                  <span>{current.storeName}</span>
                  <span>{current.storeAddress}</span>
                  {current.storePhone && <span>{current.storePhone}</span>}
                </span>
                <h2 className="text-xl font-bold">사장님이 입력한 내용</h2>
                <dl className="grid grid-cols-[88px_1fr] gap-x-3 gap-y-2.5 text-[15px]">
                  <dt className="text-muted-foreground">업종</dt>
                  <dd>{categoryName}</dd>
                  <dt className="text-muted-foreground">혜택 제목</dt>
                  <dd className="font-bold">{current.title}</dd>
                  <dt className="text-muted-foreground">카드 한 줄</dt>
                  <dd>{current.summary}</dd>
                  {current.description && (
                    <>
                      <dt className="text-muted-foreground">혜택 내용</dt>
                      <dd className="whitespace-pre-line">{current.description}</dd>
                    </>
                  )}
                  <dt className="text-muted-foreground">기간</dt>
                  <dd>{periodLabel(current.startAt, current.endAt)}</dd>
                  <dt className="text-muted-foreground">노출 동네</dt>
                  <dd>{current.regions.map((region) => region.name).join(", ")}</dd>
                  {current.linkUrl && (
                    <>
                      <dt className="text-muted-foreground">링크</dt>
                      <dd className="break-all">{current.linkUrl}</dd>
                    </>
                  )}
                </dl>
                {current.issues.length > 0 && (
                  <IssueSummary
                    issues={current.issues}
                    note="게시 중에 들어온 신고예요. 승인하면 신고는 신고 화면에 그대로 남아요."
                  />
                )}
                <div className="flex flex-col gap-1.5 rounded-xl bg-muted px-4 py-3.5 text-sm">
                  <span className="font-bold">확인할 것</span>
                  <ul className="flex list-disc flex-col gap-1 pl-4 text-secondary-foreground">
                    {CHECKLIST.map((line) => (
                      <li key={line}>{line}</li>
                    ))}
                  </ul>
                </div>
              </div>
            </div>

            <div className="flex flex-col gap-3 border-t pt-4">
              <span className="text-sm font-bold">
                반려한다면 사유{" "}
                <span className="font-normal text-muted-foreground">
                  (사장님에게 그대로 전달돼요)
                </span>
              </span>
              <div className="flex flex-wrap gap-2">
                {REJECT_REASONS.map((value) => (
                  <button
                    key={value}
                    type="button"
                    onClick={() => setReason(reason === value ? null : value)}
                    aria-pressed={reason === value}
                    className={cn(
                      "min-h-10 cursor-pointer rounded-full border px-3.5 text-sm",
                      reason === value
                        ? "border-destructive bg-destructive-soft font-bold text-destructive"
                        : "font-medium",
                    )}
                  >
                    {REJECT_REASON_LABELS[value]}
                  </button>
                ))}
              </div>
              {reason && (
                <label className="flex flex-col gap-1.5">
                  <span className="text-[13px] text-muted-foreground">
                    추가 설명 {reason === "ETC" ? "(필수)" : "(선택)"}
                  </span>
                  <Textarea
                    value={memo}
                    onChange={(e) => setMemo(e.target.value)}
                    maxLength={200}
                    placeholder="사장님이 무엇을 고치면 되는지 적어 주세요"
                  />
                </label>
              )}
              {reason === "ETC" && !memo.trim() && (
                <span className="text-[13px] text-destructive">기타 사유는 내용을 적어주세요</span>
              )}
              <div className="flex flex-wrap justify-end gap-2.5 pt-1">
                <Button
                  variant="outline"
                  size="lg"
                  disabled={busy || (reason === "ETC" && !memo.trim())}
                  onClick={() => reject(current)}
                  className={cn(
                    "h-12 rounded-xl px-[22px] text-base font-bold",
                    reason ? "border-destructive text-destructive" : "text-muted-foreground",
                  )}
                >
                  반려하기
                </Button>
                <Button
                  size="lg"
                  disabled={busy}
                  onClick={() => approve(current)}
                  className="bg-brand text-foreground hover:bg-brand/85 h-12 rounded-xl px-7 text-base font-bold"
                >
                  승인하고 다음
                </Button>
              </div>
            </div>
          </section>
        )}
      </div>
    </AdminLayout>
  );
}
