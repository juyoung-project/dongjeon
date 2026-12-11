import { useCallback, useEffect, useState, type FormEvent } from "react";
import { toast } from "sonner";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { changeRegionOpen, getOpenRegionList, searchRegionList } from "@/features/admin/api";
import type { OpenRegion, RegionSearchItem } from "@/features/admin/types";
import { regionLabel } from "@/features/region/regions";

const KEYWORD_MAX = 20;

const rowClass = "flex items-center justify-between gap-3 border-b px-4 py-3 last:border-b-0";
const actionClass =
  "min-h-10 shrink-0 cursor-pointer rounded-full border px-3.5 text-sm font-medium disabled:opacity-50";

// 오픈 동네를 열고 닫는다. 사장님은 오픈 동네에만 전단을 걸 수 있고, 닫아도 게시 중 전단은 끝날 때까지 보인다.
export function RegionSettingPage() {
  const [openRegions, setOpenRegions] = useState<OpenRegion[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [keyword, setKeyword] = useState("");
  const [results, setResults] = useState<RegionSearchItem[] | null>(null);
  const [closing, setClosing] = useState<OpenRegion | null>(null);
  const [busy, setBusy] = useState(false);

  const loadOpen = useCallback(() => {
    getOpenRegionList()
      .then((rows) => {
        setOpenRegions(rows);
        setError(null);
      })
      .catch(() => setError("오픈 동네를 불러오지 못했습니다."));
  }, []);

  useEffect(() => {
    loadOpen();
  }, [loadOpen]);

  const search = (e: FormEvent) => {
    e.preventDefault();
    if (!keyword.trim()) return;
    searchRegionList(keyword)
      .then(setResults)
      .catch(() => toast("동을 찾지 못했습니다."));
  };

  const change = async (code: string, open: boolean) => {
    setBusy(true);
    try {
      await changeRegionOpen(code, open);
      setResults(
        (prev) => prev?.map((row) => (row.code === code ? { ...row, open } : row)) ?? null,
      );
      loadOpen();
    } catch {
      toast("바꾸지 못했습니다.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <AdminLayout>
      <div className="flex flex-col gap-1">
        <h1 className="text-[26px] font-bold">지역 설정</h1>
        <span className="text-sm text-muted-foreground">
          사장님은 오픈 동네에만 전단을 걸 수 있습니다
        </span>
      </div>
      {error && <ErrorAlert message={error} />}

      <section className="flex flex-col gap-3">
        <h2 className="text-[17px] font-bold">오픈 동네</h2>
        {openRegions?.length === 0 && (
          <div className="rounded-[14px] border border-dashed border-input px-4 py-6 text-center text-sm text-muted-foreground">
            오픈 동네가 없습니다
          </div>
        )}
        {openRegions && openRegions.length > 0 && (
          <ul className="flex flex-col rounded-[14px] border">
            {openRegions.map((region) => (
              <li key={region.code} className={rowClass}>
                <span className="flex flex-col">
                  <span className="font-medium">{regionLabel(region)}</span>
                  <span className="text-xs text-muted-foreground">
                    {region.sido} · 게시 중 {region.liveLeafletCount}
                  </span>
                </span>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => setClosing(region)}
                  className={actionClass}
                >
                  닫기
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="flex flex-col gap-3">
        <h2 className="text-[17px] font-bold">동 찾기</h2>
        <form onSubmit={search} className="flex gap-2">
          <Input
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            maxLength={KEYWORD_MAX}
            placeholder="동 또는 구 이름"
            aria-label="동 또는 구 이름"
          />
          <Button type="submit" disabled={!keyword.trim()} className="min-h-11">
            찾기
          </Button>
        </form>
        {results?.length === 0 && (
          <span className="text-sm text-muted-foreground">찾는 동이 없습니다</span>
        )}
        {results && results.length > 0 && (
          <ul className="flex flex-col rounded-[14px] border">
            {results.map((region) => (
              <li key={region.code} className={rowClass}>
                <span className="flex flex-col">
                  <span className="font-medium">{regionLabel(region)}</span>
                  <span className="text-xs text-muted-foreground">{region.sido}</span>
                </span>
                {region.open ? (
                  <span className="text-sm text-muted-foreground">오픈</span>
                ) : (
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => void change(region.code, true)}
                    className={actionClass}
                  >
                    열기
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}
      </section>

      <ConfirmDialog
        open={closing !== null}
        onOpenChange={(open) => {
          if (!open) setClosing(null);
        }}
        title="오픈 동네를 닫을까요?"
        description={`${closing ? regionLabel(closing) : ""}에 사장님이 새 전단을 걸 수 없게 됩니다. 게시 중 전단은 끝날 때까지 보입니다.`}
        confirmLabel="닫기"
        destructive
        busy={busy}
        onConfirm={async () => {
          if (!closing) return;
          await change(closing.code, false);
          setClosing(null);
        }}
      />
    </AdminLayout>
  );
}
