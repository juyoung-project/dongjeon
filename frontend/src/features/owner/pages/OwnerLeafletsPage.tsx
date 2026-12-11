import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Camera, Loader2, Plus } from "lucide-react";
import { toast } from "sonner";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { EmptyState } from "@/components/common/EmptyState";
import { UnderlineTabs } from "@/components/common/UnderlineTabs";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { FormDialog } from "@/components/form/FormDialog";
import { isApiError } from "@/api/errors";
import {
  cancelReview,
  deleteLeaflet,
  extendLeaflet,
  getMyLeafletList,
  getMyWeeklyStats,
  hideLeaflet,
  repostLeaflet,
  requestReview,
} from "@/features/owner/api";
import type { OwnerLeaflet, OwnerWeeklyStats } from "@/features/owner/types";
import { useOwnerStoreContext } from "@/features/owner/ownerStoreContext";
import { WeeklyStats } from "@/features/owner/components/WeeklyStats";
import { PhaseBadge } from "@/features/owner/components/PhaseBadge";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { monthDay, periodLabel } from "@/features/leaflets/format";
import { copyLeafletLink } from "@/features/leaflets/share";
import {
  ISSUE_REASON_LABELS,
  LEAFLET_PHASE_LABELS,
  REJECT_REASON_LABELS,
  type LeafletPhase,
} from "@/features/leaflets/types";
import { ROUTES, ownerLeafletEditPath } from "@/lib/constants";
import { toDateString } from "@/lib/date";
import { toFileUrl } from "@/lib/fileUrl";
import { cn } from "@/lib/utils";

type Tab = "ALL" | LeafletPhase;

const TABS: { value: Tab; label: string }[] = [
  { value: "ALL", label: "전체" },
  { value: "DRAFT", label: LEAFLET_PHASE_LABELS.DRAFT },
  { value: "LIVE", label: "게시 중" },
  { value: "SCHEDULED", label: "예약" },
  { value: "PENDING", label: "심사 중" },
  { value: "REJECTED", label: "반려" },
  { value: "EXPIRED", label: "마감" },
  { value: "HIDDEN", label: LEAFLET_PHASE_LABELS.HIDDEN },
];

function note(leaflet: OwnerLeaflet): string {
  switch (leaflet.phase) {
    case "REJECTED":
      return [
        leaflet.rejectReason && `반려 사유: ${REJECT_REASON_LABELS[leaflet.rejectReason]}`,
        leaflet.rejectMemo,
      ]
        .filter(Boolean)
        .join(" · ");
    case "PENDING":
      return "승인되면 알림으로 알려드려요";
    case "SCHEDULED":
      return `${monthDay(leaflet.startAt)}부터 보여요`;
    case "LIVE":
      return "이웃에게 보이는 중";
    case "EXPIRED":
      return `${monthDay(leaflet.endAt)}에 마감됐어요`;
    case "DRAFT":
      return "아직 심사를 요청하지 않았어요";
    case "HIDDEN":
      return leaflet.hiddenReasons.length > 0
        ? `신고로 내려졌어요 · ${leaflet.hiddenReasons.map((r) => ISSUE_REASON_LABELS[r]).join(", ")}`
        : "내린 전단이에요";
  }
}

const MAX_PERIOD_DAYS = 90;

// yyyy-MM-dd 또는 yyyy-MM-ddTHH:mm:ss 의 날짜에 일수를 더한 yyyy-MM-dd
function addDays(value: string, days: number): string {
  const [year, month, day] = value.slice(0, 10).split("-").map(Number);
  return toDateString(new Date(year, month - 1, day + days));
}

function Cover({ leaflet, className }: { leaflet: OwnerLeaflet; className: string }) {
  if (leaflet.coverImageUrl) {
    return (
      <img
        src={toFileUrl(leaflet.coverImageUrl)}
        alt=""
        className={cn("shrink-0 bg-[#FFF3C4] object-cover", className)}
      />
    );
  }
  return (
    <LeafletThumb
      categoryCode={leaflet.categoryCode}
      summary={leaflet.summary}
      className={className}
    />
  );
}

const actionClass =
  "inline-flex min-h-9 cursor-pointer items-center rounded-lg px-2.5 text-sm font-bold text-brand-strong hover:underline disabled:cursor-not-allowed disabled:opacity-50";
const dangerClass = cn(actionClass, "text-destructive");

interface LeafletActionsProps {
  leaflet: OwnerLeaflet;
  disabled: boolean;
  onRequestReview: (leaflet: OwnerLeaflet) => void;
  onCancelReview: (leaflet: OwnerLeaflet) => void;
  onExtend: (leaflet: OwnerLeaflet) => void;
  onHide: (leaflet: OwnerLeaflet) => void;
  onDelete: (leaflet: OwnerLeaflet) => void;
  onRepost: (leaflet: OwnerLeaflet) => void;
}

// 단계별로 쓸 수 있는 동작만 보여 준다. 서버도 같은 규칙으로 막는다(허용되지 않으면 409).
function LeafletActions({ leaflet, disabled, ...on }: LeafletActionsProps) {
  const edit = (label: string) => (
    <Link to={ownerLeafletEditPath(leaflet.id)} className={actionClass}>
      {label}
    </Link>
  );
  const button = (label: string, onClick: () => void, className = actionClass) => (
    <button type="button" onClick={onClick} disabled={disabled} className={className}>
      {label}
    </button>
  );
  switch (leaflet.phase) {
    case "DRAFT":
      return (
        <div className="flex flex-wrap items-center md:justify-end">
          {edit("수정")}
          {button("심사 요청", () => on.onRequestReview(leaflet))}
          {button("삭제", () => on.onDelete(leaflet), dangerClass)}
        </div>
      );
    case "PENDING":
      return (
        <div className="flex flex-wrap items-center md:justify-end">
          {button("요청 취소", () => on.onCancelReview(leaflet))}
        </div>
      );
    case "REJECTED":
      return (
        <div className="flex flex-wrap items-center md:justify-end">{edit("고쳐서 다시 요청")}</div>
      );
    case "SCHEDULED":
    case "LIVE":
      return (
        <div className="flex flex-wrap items-center md:justify-end">
          {edit("수정")}
          {/* 게시 예정 전단 링크는 시작 전까지 마감 안내로 열려 게시 중일 때만 둔다. */}
          {leaflet.phase === "LIVE" && button("링크 복사", () => void copyLeafletLink(leaflet.id))}
          {button("기간 연장", () => on.onExtend(leaflet))}
          {button("내리기", () => on.onHide(leaflet), dangerClass)}
        </div>
      );
    case "EXPIRED":
    case "HIDDEN":
      return (
        <div className="flex flex-wrap items-center md:justify-end">
          {button("다시 올리기", () => on.onRepost(leaflet))}
        </div>
      );
  }
}

export function OwnerLeafletsPage() {
  const navigate = useNavigate();
  const { current } = useOwnerStoreContext();
  const store = current?.store ?? null;
  const storeId = store?.id;
  const [loaded, setLoaded] = useState(false);
  const [stats, setStats] = useState<OwnerWeeklyStats | null>(null);
  const [leaflets, setLeaflets] = useState<OwnerLeaflet[]>([]);
  const [tab, setTab] = useState<Tab>("ALL");
  const [error, setError] = useState<string | null>(null);
  const [working, setWorking] = useState(false);
  const [hideTarget, setHideTarget] = useState<OwnerLeaflet | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<OwnerLeaflet | null>(null);
  const [extendTarget, setExtendTarget] = useState<OwnerLeaflet | null>(null);
  const [newEndDate, setNewEndDate] = useState("");
  const [extendError, setExtendError] = useState<string | null>(null);

  useEffect(() => {
    if (storeId === undefined) return;
    let ignore = false;
    Promise.all([getMyWeeklyStats(storeId), getMyLeafletList(storeId)])
      .then(([statsResult, leafletsResult]) => {
        if (ignore) return;
        setStats(statsResult);
        setLeaflets(leafletsResult);
        setLoaded(true);
      })
      .catch(() => {
        if (!ignore) setError("내 전단을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.");
      });
    return () => {
      ignore = true;
    };
  }, [storeId]);

  const reloadLeaflets = useCallback(async () => {
    if (storeId === undefined) return;
    setLeaflets(await getMyLeafletList(storeId));
  }, [storeId]);

  // 동작이 실패하면 서버 메시지를 알리고, 성공·실패와 상관없이 목록을 다시 읽어 화면을 서버 상태에 맞춘다.
  const run = async (
    action: (storeId: number) => Promise<unknown>,
    done: string,
  ): Promise<boolean> => {
    if (storeId === undefined) return false;
    setWorking(true);
    try {
      await action(storeId);
      toast(done);
      return true;
    } catch (e) {
      toast(isApiError(e) ? e.message : "처리하지 못했어요. 잠시 뒤 다시 시도해 주세요.");
      return false;
    } finally {
      await reloadLeaflets().catch(() => setError("목록을 새로 읽지 못했어요. 새로고침해 주세요."));
      setWorking(false);
    }
  };

  const repost = async (leaflet: OwnerLeaflet) => {
    if (storeId === undefined) return;
    setWorking(true);
    try {
      navigate(ownerLeafletEditPath(await repostLeaflet(storeId, leaflet.id)));
    } catch (e) {
      toast(isApiError(e) ? e.message : "처리하지 못했어요. 잠시 뒤 다시 시도해 주세요.");
      setWorking(false);
    }
  };

  const openExtend = (leaflet: OwnerLeaflet) => {
    setExtendTarget(leaflet);
    setNewEndDate("");
    setExtendError(null);
  };

  const submitExtend = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!extendTarget || !newEndDate || storeId === undefined) return;
    setWorking(true);
    try {
      await extendLeaflet(storeId, extendTarget.id, newEndDate);
      toast("기간을 늘렸어요.");
      setExtendTarget(null);
    } catch (err) {
      setExtendError(
        isApiError(err) ? err.message : "기간을 늘리지 못했어요. 잠시 뒤 다시 시도해 주세요.",
      );
    }
    await reloadLeaflets().catch(() => setError("목록을 새로 읽지 못했어요. 새로고침해 주세요."));
    setWorking(false);
  };

  const actions = {
    disabled: working,
    onRequestReview: (leaflet: OwnerLeaflet) =>
      void run((id) => requestReview(id, leaflet.id), "심사를 요청했어요. 승인되면 알려드려요."),
    onCancelReview: (leaflet: OwnerLeaflet) =>
      void run((id) => cancelReview(id, leaflet.id), "심사 요청을 취소했어요."),
    onExtend: openExtend,
    onHide: setHideTarget,
    onDelete: setDeleteTarget,
    onRepost: (leaflet: OwnerLeaflet) => void repost(leaflet),
  };

  const rejected = leaflets.find((leaflet) => leaflet.phase === "REJECTED");
  const rows = tab === "ALL" ? leaflets : leaflets.filter((leaflet) => leaflet.phase === tab);
  const count = (value: Tab) =>
    value === "ALL"
      ? leaflets.length
      : leaflets.filter((leaflet) => leaflet.phase === value).length;

  return (
    <>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="text-[26px] leading-tight font-extrabold tracking-[-0.03em] md:text-[32px]">
            {store?.name ?? "내 전단"}
          </h1>
          {stats && (
            <p className="text-[15px] text-muted-foreground md:text-base">
              이번 주 이웃 {stats.views.toLocaleString()}명이 전단을 봤어요
            </p>
          )}
        </div>
        <Link
          to={ROUTES.ownerLeafletNew}
          className="hidden min-h-12 items-center gap-2 rounded-xl bg-brand px-5 text-base font-bold text-foreground hover:bg-brand/85 md:flex"
        >
          <Plus className="size-5" strokeWidth={2.2} aria-hidden />새 전단 올리기
        </Link>
      </div>

      {storeId === undefined && <ErrorAlert message="등록된 가게가 없어요." />}
      {error && <ErrorAlert message={error} />}

      {loaded ? (
        <>
          <div className="flex flex-col gap-4 md:flex-row md:flex-wrap">
            {stats && (
              <div className="md:flex-[1_1_520px]">
                <WeeklyStats stats={stats} />
              </div>
            )}
            {rejected && (
              <section className="flex flex-col gap-2.5 rounded-[18px] bg-brand-tint p-6 md:flex-[1_1_300px] md:p-7">
                <h2 className="text-[17px] font-bold">반려된 전단이 있어요</h2>
                <p className="text-[15px] leading-relaxed text-[#3A3328]">
                  「{rejected.title}」
                  {rejected.rejectReason && ` · ${REJECT_REASON_LABELS[rejected.rejectReason]}`}
                  {rejected.rejectMemo && (
                    <>
                      <br />
                      {rejected.rejectMemo}
                    </>
                  )}
                </p>
                <Link
                  to={ownerLeafletEditPath(rejected.id)}
                  className="flex min-h-11 items-center self-start rounded-xl bg-brand px-4 text-[15px] font-bold text-foreground hover:bg-brand/85"
                >
                  고쳐서 다시 요청
                </Link>
              </section>
            )}
          </div>

          <section className="flex flex-col gap-3.5">
            <h2 className="text-lg font-bold tracking-[-0.02em] md:text-xl">내 전단</h2>
            <UnderlineTabs
              label="전단 상태"
              value={tab}
              onChange={setTab}
              options={TABS.map((option) => ({
                value: option.value,
                label: `${option.label} ${count(option.value)}`,
              }))}
            />

            {rows.length === 0 && <EmptyState title="이 상태의 전단이 없어요." />}

            {/* 좁은 화면: 카드 목록 */}
            <div className="flex flex-col gap-3 md:hidden">
              {rows.map((leaflet) => (
                <article key={leaflet.id} className="flex flex-col gap-2.5 rounded-2xl border p-4">
                  <div className="flex gap-3">
                    <Cover leaflet={leaflet} className="size-16 rounded-[10px] p-2 text-[13px]" />
                    <div className="flex min-w-0 flex-1 flex-col gap-1">
                      <PhaseBadge phase={leaflet.phase} />
                      <span className="text-base font-bold">{leaflet.title}</span>
                      <span className="flex flex-wrap gap-x-2 text-[13px] text-muted-foreground">
                        <span>{periodLabel(leaflet.startAt, leaflet.endAt)}</span>
                        <span>조회 {leaflet.viewCount.toLocaleString()}</span>
                        <span>저장 {leaflet.saveCount.toLocaleString()}</span>
                      </span>
                    </div>
                  </div>
                  {leaflet.phase === "REJECTED" && (
                    <p className="rounded-[10px] bg-[#FDF0EE] px-3 py-2.5 text-sm leading-normal text-[#8C2116]">
                      {note(leaflet)}
                    </p>
                  )}
                  <LeafletActions leaflet={leaflet} {...actions} />
                </article>
              ))}
            </div>

            {/* 넓은 화면: 표 */}
            {rows.length > 0 && (
              <div className="hidden overflow-x-auto md:block">
                <table className="w-full min-w-[760px] border-collapse text-[15px]">
                  <thead>
                    <tr className="text-left text-[13px] text-muted-foreground">
                      <th className="border-b px-2 py-2.5 font-medium">전단</th>
                      <th className="border-b px-2 py-2.5 font-medium">상태</th>
                      <th className="border-b px-2 py-2.5 font-medium">기간</th>
                      <th className="border-b px-2 py-2.5 text-right font-medium">조회</th>
                      <th className="border-b px-2 py-2.5 text-right font-medium">저장</th>
                      <th className="border-b px-2 py-2.5 text-right font-medium">관리</th>
                    </tr>
                  </thead>
                  <tbody>
                    {rows.map((leaflet) => (
                      <tr key={leaflet.id} className="border-b border-[#F3F3F1] last:border-0">
                        <td className="px-2 py-3.5">
                          <div className="flex items-center gap-3">
                            <Cover
                              leaflet={leaflet}
                              className="size-12 rounded-lg p-1.5 text-[11px]"
                            />
                            <div className="flex flex-col gap-0.5">
                              <span className="font-bold">{leaflet.title}</span>
                              <span
                                className={cn(
                                  "text-[13px]",
                                  leaflet.phase === "REJECTED"
                                    ? "text-destructive"
                                    : "text-muted-foreground",
                                )}
                              >
                                {note(leaflet)}
                              </span>
                            </div>
                          </div>
                        </td>
                        <td className="px-2 py-3.5">
                          <PhaseBadge phase={leaflet.phase} />
                        </td>
                        <td className="px-2 py-3.5 text-secondary-foreground">
                          {periodLabel(leaflet.startAt, leaflet.endAt)}
                        </td>
                        <td className="px-2 py-3.5 text-right">
                          {leaflet.viewCount.toLocaleString()}
                        </td>
                        <td className="px-2 py-3.5 text-right">
                          {leaflet.saveCount.toLocaleString()}
                        </td>
                        <td className="px-2 py-3.5 text-right">
                          <LeafletActions leaflet={leaflet} {...actions} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      ) : (
        !error &&
        storeId !== undefined && (
          <Loader2
            aria-label="불러오는 중"
            className="mx-auto size-6 animate-spin text-muted-foreground"
          />
        )
      )}

      {/* 좁은 화면에서는 아래에 떠 있는 큰 버튼으로 올린다(앱 시안). */}
      <div className="h-16 md:hidden" aria-hidden />
      <Link
        to={ROUTES.ownerLeafletNew}
        className="fixed inset-x-5 bottom-[max(1.5rem,env(safe-area-inset-bottom))] z-40 flex h-14 items-center justify-center gap-2 rounded-2xl bg-brand text-[17px] font-bold text-foreground shadow-[0_6px_16px_rgba(31,29,26,0.12)] hover:bg-brand/85 md:hidden"
      >
        <Camera className="size-[22px]" aria-hidden />
        전단 사진 올리기
      </Link>

      <ConfirmDialog
        open={hideTarget !== null}
        onOpenChange={(open) => !open && setHideTarget(null)}
        title="전단을 내릴까요?"
        description="내리면 이웃에게 더 이상 보이지 않아요. 내린 전단은 '다시 올리기'로 새 전단을 만들어야 해요."
        confirmLabel="내리기"
        destructive
        busy={working}
        onConfirm={() =>
          hideTarget ? run((id) => hideLeaflet(id, hideTarget.id), "전단을 내렸어요.") : undefined
        }
      />
      <ConfirmDialog
        open={deleteTarget !== null}
        onOpenChange={(open) => !open && setDeleteTarget(null)}
        title="전단을 삭제할까요?"
        description="삭제한 전단은 되돌릴 수 없어요."
        confirmLabel="삭제"
        destructive
        busy={working}
        onConfirm={() =>
          deleteTarget
            ? run((id) => deleteLeaflet(id, deleteTarget.id), "전단을 삭제했어요.")
            : undefined
        }
      />
      <FormDialog
        open={extendTarget !== null}
        onOpenChange={(open) => !open && setExtendTarget(null)}
        title="기간 연장"
        description={
          extendTarget &&
          `「${extendTarget.title}」의 끝나는 날짜를 늘려요. 시작일부터 최대 ${MAX_PERIOD_DAYS}일까지 가능해요.`
        }
        dirty={newEndDate !== ""}
        onSubmit={submitExtend}
        submitLabel="연장"
        submitting={working}
        submitDisabled={!newEndDate}
        error={extendError}
      >
        {extendTarget && (
          <label className="flex flex-col gap-2">
            <span className="text-sm font-bold">새 끝나는 날짜</span>
            <input
              type="date"
              value={newEndDate}
              min={addDays(extendTarget.endAt, 1)}
              max={addDays(extendTarget.startAt, MAX_PERIOD_DAYS - 1)}
              onChange={(e) => setNewEndDate(e.target.value)}
              className="h-12 w-full rounded-xl border bg-background px-3 text-base outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
            />
            <span className="text-[13px] text-muted-foreground">
              지금은 {extendTarget.endAt.slice(0, 10)}까지예요.
            </span>
          </label>
        )}
      </FormDialog>
    </>
  );
}
