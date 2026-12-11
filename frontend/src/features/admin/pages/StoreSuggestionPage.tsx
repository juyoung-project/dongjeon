import { useCallback, useEffect, useRef, useState } from "react";
import { toast } from "sonner";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { SegmentedControl } from "@/components/common/SegmentedControl";
import { changeStoreSuggestionStatus, getStoreSuggestionList } from "@/features/admin/api";
import { agoLabel } from "@/features/admin/format";
import type { SuggestionRegionGroup, SuggestionStoreGroup } from "@/features/admin/types";
import { SUGGESTION_STATUS_LABELS, type SuggestionStatus } from "@/features/suggestion/types";
import { isApiError } from "@/api/errors";

type Filter = SuggestionStatus | "ALL";

const STATUSES = Object.keys(SUGGESTION_STATUS_LABELS) as SuggestionStatus[];

const FILTER_OPTIONS: { value: Filter; label: string }[] = [
  ...STATUSES.map((value) => ({ value, label: SUGGESTION_STATUS_LABELS[value] })),
  { value: "ALL", label: "전체" },
];

// 이웃이 빈 동네에서 남긴 가게 추천. 찾아갈 가게를 고르고 진행 상태를 남긴다.
export function StoreSuggestionPage() {
  const [filter, setFilter] = useState<Filter>("RECEIVED");
  const [groups, setGroups] = useState<SuggestionRegionGroup[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  // 늦게 도착한 이전 필터의 결과가 최신 결과를 덮지 않게 한다.
  const request = useRef(0);

  const load = useCallback(() => {
    const current = ++request.current;
    getStoreSuggestionList(filter)
      .then((data) => {
        if (current !== request.current) return;
        setGroups(data);
        setError(null);
      })
      .catch(() => {
        if (current === request.current) setError("추천 목록을 불러오지 못했습니다.");
      });
  }, [filter]);

  useEffect(() => {
    load();
  }, [load]);

  // 받음 목록을 보는 동안에는 그 목록으로 배지를 세고, 다른 상태를 볼 때는 레이아웃이 받음 수를 불러온다.
  const badge =
    filter === "RECEIVED"
      ? { suggestionCount: groups?.reduce((sum, group) => sum + group.stores.length, 0) }
      : {};

  const change = async (
    group: SuggestionRegionGroup,
    store: SuggestionStoreGroup,
    toStatus: SuggestionStatus,
  ) => {
    setBusy(true);
    try {
      await changeStoreSuggestionStatus({
        regionCode: group.regionCode,
        normalizedName: store.normalizedName,
        fromStatus: store.status,
        toStatus,
      });
      toast(`${store.name}: ${SUGGESTION_STATUS_LABELS[toStatus]}`);
    } catch (e) {
      toast(isApiError(e) && e.status === 409 ? e.message : "상태를 바꾸지 못했습니다.");
    } finally {
      setBusy(false);
      load();
    }
  };

  return (
    <AdminLayout {...badge}>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="text-[26px] font-bold">가게 추천</h1>
          <span className="text-sm text-muted-foreground">
            전단이 없는 동네에서 이웃이 추천한 가게
          </span>
        </div>
        <SegmentedControl
          label="상태"
          value={filter}
          options={FILTER_OPTIONS}
          onChange={setFilter}
        />
      </div>

      {error && <ErrorAlert message={error} />}

      {groups?.length === 0 && (
        <div className="rounded-[14px] border border-dashed border-input px-4 py-8 text-center text-sm text-muted-foreground">
          추천이 없습니다
        </div>
      )}

      <div className="flex flex-col gap-4">
        {groups?.map((group) => (
          <details key={group.regionCode} open className="rounded-[18px] border">
            <summary className="flex cursor-pointer items-center justify-between gap-3 px-5 py-4">
              <span className="text-[17px] font-bold">{group.regionName}</span>
              <span className="text-sm text-muted-foreground">추천 {group.count}건</span>
            </summary>
            <ul className="flex flex-col border-t">
              {group.stores.map((store) => (
                <li
                  key={`${store.normalizedName}-${store.status}`}
                  className="flex flex-col gap-2 border-b px-5 py-3.5 last:border-b-0 md:flex-row md:items-center md:justify-between"
                >
                  <div className="flex min-w-0 flex-col gap-1">
                    <span className="flex flex-wrap items-center gap-2">
                      <span className="text-[15px] font-bold">{store.name}</span>
                      <span className="rounded-md bg-muted px-2 py-0.5 text-xs font-bold text-secondary-foreground">
                        {store.count}명
                      </span>
                      <span className="rounded-md bg-muted px-2 py-0.5 text-xs text-secondary-foreground">
                        {SUGGESTION_STATUS_LABELS[store.status]}
                      </span>
                      <span className="text-xs text-muted-foreground">
                        마지막 추천 {agoLabel(store.lastSuggestedAt)}
                      </span>
                    </span>
                    {store.memos.length > 0 && (
                      <ul className="flex flex-col gap-0.5 text-sm text-secondary-foreground">
                        {store.memos.map((memo, index) => (
                          <li key={index} className="break-all">
                            {memo}
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                  <div className="flex shrink-0 flex-wrap gap-1.5">
                    {STATUSES.filter((value) => value !== store.status).map((value) => (
                      <button
                        key={value}
                        type="button"
                        disabled={busy}
                        onClick={() => void change(group, store, value)}
                        className="min-h-10 cursor-pointer rounded-full border px-3.5 text-sm font-medium disabled:opacity-50"
                      >
                        {SUGGESTION_STATUS_LABELS[value]}
                      </button>
                    ))}
                  </div>
                </li>
              ))}
            </ul>
          </details>
        ))}
      </div>
    </AdminLayout>
  );
}
