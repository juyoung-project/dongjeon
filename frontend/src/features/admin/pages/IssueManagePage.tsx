import { useEffect, useState } from "react";
import { toast } from "sonner";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { dismissIssues, getIssueQueue, hideReportedLeaflet } from "@/features/admin/api";
import { IssueSummary } from "@/features/admin/components/IssueSummary";
import { agoLabel } from "@/features/admin/format";
import type { IssueQueueItem } from "@/features/admin/types";
import { getCategoryList } from "@/features/leaflets/api";
import { periodLabel } from "@/features/leaflets/format";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { LEAFLET_PHASE_LABELS, type Category } from "@/features/leaflets/types";
import { isApiError } from "@/api/errors";
import { cn } from "@/lib/utils";

// 내릴 수 없는 묶음에 보여 줄 이유. 심사 중이면 심사 화면에서 신고를 함께 보고 판단한다.
function notHideableReason(item: IssueQueueItem): string {
  return item.phase === "PENDING"
    ? "재심사 중이라 지금은 내릴 수 없어요. 심사 화면에서 신고를 함께 볼 수 있어요."
    : "이미 게시되지 않는 전단이에요. 문제없음으로 닫아 주세요.";
}

export function IssueManagePage() {
  const [queue, setQueue] = useState<IssueQueueItem[] | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [memo, setMemo] = useState("");
  const [photoIndex, setPhotoIndex] = useState(0);
  const [hideOpen, setHideOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([getIssueQueue(), getCategoryList()])
      .then(([queueResult, categoryResult]) => {
        setQueue(queueResult);
        setCategories(categoryResult);
      })
      .catch(() => setError("신고 목록을 불러오지 못했어요."));
  }, []);

  const current = queue?.find((item) => item.leafletId === selectedId) ?? queue?.[0];
  const photos = current?.imageUrls ?? [];
  const photo = photos[photoIndex] ?? photos[0];
  const categoryName = categories.find((c) => c.code === current?.categoryCode)?.name;

  const select = (leafletId: number) => {
    setSelectedId(leafletId);
    setMemo("");
    setPhotoIndex(0);
  };

  // 처리한 묶음을 빼고 바로 다음 묶음을 연다.
  const removeFromQueue = (item: IssueQueueItem) => {
    const rest = (queue ?? []).filter((row) => row.leafletId !== item.leafletId);
    setQueue(rest);
    setSelectedId(rest[0]?.leafletId ?? null);
    setMemo("");
    setPhotoIndex(0);
  };

  // 이미 처리된 묶음(IH409)은 목록에서 뺀다. 내릴 수 없게 된 전단(L409)은 문제없음으로 닫아야 하므로 남긴다.
  const run = async (item: IssueQueueItem, action: () => Promise<void>, message: string) => {
    setBusy(true);
    try {
      await action();
      removeFromQueue(item);
      toast(message);
    } catch (e) {
      if (isApiError(e) && e.status === 409) {
        if (e.code === "IH409") removeFromQueue(item);
        toast(e.message);
      } else {
        toast("처리하지 못했어요. 잠시 뒤 다시 시도해 주세요.");
      }
    } finally {
      setBusy(false);
    }
  };

  const memoValue = memo.trim() || null;

  const hide = (item: IssueQueueItem) =>
    run(
      item,
      () => hideReportedLeaflet(item.leafletId, memoValue),
      `내렸어요 · 「${item.title}」이 더 이상 이웃에게 보이지 않아요`,
    );

  const dismiss = (item: IssueQueueItem) =>
    run(item, () => dismissIssues(item.leafletId, memoValue), "문제없음으로 닫았어요");

  return (
    <AdminLayout issueCount={queue?.length}>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="text-[26px] font-bold">신고</h1>
          <span className="text-sm text-muted-foreground">
            이웃이 알린 잘못된 정보를 확인하고 전단을 내리거나 문제없음으로 닫아요
          </span>
        </div>
      </div>

      {error && <ErrorAlert message={error} />}

      <div className="flex flex-col gap-5 lg:flex-row lg:items-start">
        <section aria-label="신고 목록" className="flex flex-col gap-2 lg:w-[360px] lg:shrink-0">
          {queue?.length === 0 && (
            <div className="rounded-[14px] border border-dashed border-input px-4 py-8 text-center text-sm text-muted-foreground">
              처리할 신고가 없어요
            </div>
          )}
          {queue?.map((item) => {
            const on = item.leafletId === current?.leafletId;
            return (
              <button
                key={item.leafletId}
                type="button"
                onClick={() => select(item.leafletId)}
                aria-pressed={on}
                className={cn(
                  "flex cursor-pointer flex-col items-start gap-1 rounded-[14px] border-[1.5px] px-4 py-3.5 text-left",
                  on ? "border-brand bg-[#FFF8E6]" : "border-border bg-background",
                )}
              >
                <span className="flex w-full justify-between gap-2">
                  <span className="text-[15px] font-bold">{item.title}</span>
                  <span className="text-xs whitespace-nowrap text-muted-foreground">
                    {agoLabel(item.issues[0].createdAt)}
                  </span>
                </span>
                <span className="text-[13px] text-secondary-foreground">{item.storeName}</span>
                <span className="flex flex-wrap gap-1.5">
                  <span className="rounded-md bg-destructive-soft px-2 py-0.5 text-xs font-bold text-destructive">
                    신고 {item.issues.length}건
                  </span>
                  <span className="rounded-md bg-muted px-2 py-0.5 text-xs font-bold text-secondary-foreground">
                    {LEAFLET_PHASE_LABELS[item.phase]}
                  </span>
                  {item.storeStatus === "INACTIVE" && (
                    <span className="rounded-md bg-muted px-2 py-0.5 text-xs font-bold text-secondary-foreground">
                      정지된 가게
                    </span>
                  )}
                </span>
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
                  {current.storePhone && <span>{current.storePhone}</span>}
                </span>
                <IssueSummary issues={current.issues} />
                <dl className="grid grid-cols-[88px_1fr] gap-x-3 gap-y-2.5 text-[15px]">
                  <dt className="text-muted-foreground">단계</dt>
                  <dd>{LEAFLET_PHASE_LABELS[current.phase]}</dd>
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
                  {current.linkUrl && (
                    <>
                      <dt className="text-muted-foreground">링크</dt>
                      <dd className="break-all">{current.linkUrl}</dd>
                    </>
                  )}
                </dl>
              </div>
            </div>

            <div className="flex flex-col gap-3 border-t pt-4">
              <label className="flex flex-col gap-1.5">
                <span className="text-[13px] text-muted-foreground">
                  처리 메모 (선택, 관리자만 봐요)
                </span>
                <Textarea value={memo} onChange={(e) => setMemo(e.target.value)} maxLength={200} />
              </label>
              {!current.hideable && (
                <span className="text-[13px] text-muted-foreground">
                  {notHideableReason(current)}
                </span>
              )}
              <div className="flex flex-wrap justify-end gap-2.5 pt-1">
                <Button
                  variant="outline"
                  size="lg"
                  disabled={busy}
                  onClick={() => dismiss(current)}
                  className="h-12 rounded-xl px-[22px] text-base font-bold"
                >
                  문제없음
                </Button>
                <Button
                  variant="destructive"
                  size="lg"
                  disabled={busy || !current.hideable}
                  onClick={() => setHideOpen(true)}
                  className="h-12 rounded-xl px-7 text-base font-bold"
                >
                  내리기
                </Button>
              </div>
            </div>

            <ConfirmDialog
              open={hideOpen}
              onOpenChange={setHideOpen}
              title="이 전단을 내릴까요?"
              description="이웃에게 더 이상 보이지 않아요. 사장님 화면에는 신고 사유와 함께 내려졌다고 보여요."
              confirmLabel="내리기"
              destructive
              busy={busy}
              onConfirm={() => hide(current)}
            />
          </section>
        )}
      </div>
    </AdminLayout>
  );
}
