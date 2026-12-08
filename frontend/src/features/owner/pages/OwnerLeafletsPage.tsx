import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Camera, Plus } from "lucide-react";
import { OwnerLayout } from "@/components/layout/OwnerLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { getMyLeaflets, getMyStoreOrNull, getMyWeeklyStats } from "@/features/owner/api";
import type { OwnerLeaflet, OwnerWeeklyStats, StoreDetail } from "@/features/owner/types";
import { WeeklyStats } from "@/features/owner/components/WeeklyStats";
import { PhaseBadge } from "@/features/owner/components/PhaseBadge";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { monthDay, periodLabel } from "@/features/leaflets/format";
import { REJECT_REASON_LABELS, type LeafletPhase } from "@/features/leaflets/types";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

type Tab = "ALL" | LeafletPhase;

const TABS: { value: Tab; label: string }[] = [
  { value: "ALL", label: "전체" },
  { value: "LIVE", label: "게시 중" },
  { value: "SCHEDULED", label: "예약" },
  { value: "PENDING", label: "심사 중" },
  { value: "REJECTED", label: "반려" },
  { value: "EXPIRED", label: "마감" },
];

function note(leaflet: OwnerLeaflet): string {
  switch (leaflet.phase) {
    case "REJECTED":
      return leaflet.rejectReason ? `반려 사유: ${REJECT_REASON_LABELS[leaflet.rejectReason]}` : "";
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
      return "내린 전단이에요";
  }
}

// 반려된 전단은 고쳐서 다시, 마감된 전단은 같은 내용으로 다시 올린다. 그 밖의 관리 기능은 API 와 함께 붙인다.
function ActionLink({ leaflet }: { leaflet: OwnerLeaflet }) {
  if (leaflet.phase === "REJECTED") {
    return (
      <Link to={ROUTES.ownerLeafletNew} className="font-bold text-brand-strong hover:underline">
        고치기
      </Link>
    );
  }
  if (leaflet.phase === "EXPIRED") {
    return (
      <Link to={ROUTES.ownerLeafletNew} className="font-bold text-brand-strong hover:underline">
        다시 올리기
      </Link>
    );
  }
  return null;
}

export function OwnerLeafletsPage() {
  const [store, setStore] = useState<StoreDetail | null>(null);
  const [stats, setStats] = useState<OwnerWeeklyStats | null>(null);
  const [leaflets, setLeaflets] = useState<OwnerLeaflet[]>([]);
  const [tab, setTab] = useState<Tab>("ALL");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([getMyStoreOrNull(), getMyWeeklyStats(), getMyLeaflets()])
      .then(([storeResult, statsResult, leafletsResult]) => {
        setStore(storeResult);
        setStats(statsResult);
        setLeaflets(leafletsResult);
      })
      .catch(() => setError("내 전단을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요."));
  }, []);

  const rejected = leaflets.find((leaflet) => leaflet.phase === "REJECTED");
  const rows = tab === "ALL" ? leaflets : leaflets.filter((leaflet) => leaflet.phase === tab);
  const count = (value: Tab) =>
    value === "ALL"
      ? leaflets.length
      : leaflets.filter((leaflet) => leaflet.phase === value).length;

  return (
    <OwnerLayout storeName={store?.name}>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <span className="text-[13px] text-muted-foreground md:hidden">{store?.name}</span>
          <h1 className="text-[22px] font-bold md:text-[28px]">
            {stats ? (
              <>
                사장님, 이번 주 전단을 <span className="text-point">{stats.views}명</span>이 봤어요
              </>
            ) : (
              "내 전단"
            )}
          </h1>
        </div>
        <Link
          to={ROUTES.ownerLeafletNew}
          className="hidden min-h-[52px] items-center gap-2 rounded-[14px] bg-brand px-[22px] text-base font-bold md:flex"
        >
          <Plus className="size-5" strokeWidth={2.2} aria-hidden />새 전단 올리기
        </Link>
      </div>

      {error && <ErrorAlert message={error} />}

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
              to={ROUTES.ownerLeafletNew}
              className="flex min-h-11 items-center self-start rounded-xl bg-primary px-4 text-[15px] font-bold text-primary-foreground"
            >
              고쳐서 다시 요청
            </Link>
          </section>
        )}
      </div>

      <section className="flex flex-col gap-3.5 md:rounded-[18px] md:border md:px-[22px] md:py-5">
        <div className="flex items-center gap-2 overflow-x-auto pb-1 md:flex-wrap md:pb-0">
          <h2 className="mr-2 hidden text-lg font-bold md:block">내 전단</h2>
          {TABS.map((option) => (
            <button
              key={option.value}
              type="button"
              onClick={() => setTab(option.value)}
              aria-pressed={tab === option.value}
              className={cn(
                "min-h-10 shrink-0 cursor-pointer rounded-full border px-3.5 text-sm",
                tab === option.value
                  ? "border-primary bg-primary font-bold text-primary-foreground"
                  : "font-medium",
              )}
            >
              {option.label} {count(option.value)}
            </button>
          ))}
        </div>

        {rows.length === 0 && (
          <p className="py-10 text-center text-sm text-muted-foreground">
            이 상태의 전단이 없어요.
          </p>
        )}

        {/* 좁은 화면: 카드 목록 */}
        <div className="flex flex-col gap-3 md:hidden">
          {rows.map((leaflet) => (
            <article key={leaflet.id} className="flex flex-col gap-2.5 rounded-2xl border p-4">
              <div className="flex gap-3">
                <LeafletThumb
                  categoryCode={leaflet.categoryCode}
                  summary={leaflet.summary}
                  className="size-16 rounded-[10px] p-2 text-[13px]"
                />
                <div className="flex min-w-0 flex-1 flex-col gap-1">
                  <PhaseBadge phase={leaflet.phase} />
                  <span className="text-base font-bold">{leaflet.title}</span>
                  <span className="text-[13px] text-muted-foreground">
                    {periodLabel(leaflet.startAt, leaflet.endAt)} · 조회 {leaflet.viewCount} · 저장{" "}
                    {leaflet.saveCount}
                  </span>
                </div>
              </div>
              {leaflet.phase === "REJECTED" && (
                <p className="rounded-[10px] bg-[#FDF0EE] px-3 py-2.5 text-sm leading-normal text-[#8C2116]">
                  {note(leaflet)}
                </p>
              )}
              <div className="text-sm">
                <ActionLink leaflet={leaflet} />
              </div>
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
                        <LeafletThumb
                          categoryCode={leaflet.categoryCode}
                          summary={leaflet.summary}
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
                    <td className="px-2 py-3.5 text-right">{leaflet.viewCount.toLocaleString()}</td>
                    <td className="px-2 py-3.5 text-right">{leaflet.saveCount.toLocaleString()}</td>
                    <td className="px-2 py-3.5 text-right">
                      <ActionLink leaflet={leaflet} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* 좁은 화면에서는 아래에 떠 있는 큰 버튼으로 올린다(앱 시안). */}
      <div className="h-16 md:hidden" aria-hidden />
      <Link
        to={ROUTES.ownerLeafletNew}
        className="fixed inset-x-5 bottom-[max(1.5rem,env(safe-area-inset-bottom))] z-40 flex h-14 items-center justify-center gap-2 rounded-2xl bg-brand text-[17px] font-bold shadow-[0_6px_16px_rgba(31,29,26,0.12)] md:hidden"
      >
        <Camera className="size-[22px]" aria-hidden />
        전단 사진 올리기
      </Link>
    </OwnerLayout>
  );
}
