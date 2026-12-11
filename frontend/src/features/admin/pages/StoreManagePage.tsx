import { useCallback, useEffect, useRef, useState, type FormEvent } from "react";
import { toast } from "sonner";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { EmptyState } from "@/components/common/EmptyState";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { Pager } from "@/components/common/Pager";
import { SegmentedControl } from "@/components/common/SegmentedControl";
import { FormDialog } from "@/components/form/FormDialog";
import { FormField } from "@/components/form/FormField";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogBody,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Textarea } from "@/components/ui/textarea";
import { getStore, getStoreList, resumeStore, suspendStore } from "@/features/admin/api";
import type { AdminStoreDetail, AdminStoreSummary } from "@/features/admin/types";
import { LEAFLET_PHASE_LABELS, type LeafletPhase } from "@/features/leaflets/types";
import type { StoreStatus } from "@/features/owner/types";
import { isApiError } from "@/api/errors";
import type { PageResponse } from "@/types/api";

type StatusFilter = "ALL" | StoreStatus;

const STATUS_OPTIONS: { value: StatusFilter; label: string }[] = [
  { value: "ALL", label: "전체" },
  { value: "ACTIVE", label: "활성" },
  { value: "INACTIVE", label: "정지" },
];

const STATUS_LABELS: Record<StoreStatus, string> = { ACTIVE: "활성", INACTIVE: "정지" };

const REASON_MAX_LENGTH = 200;

function dateLabel(value: string): string {
  return new Date(value).toLocaleDateString("ko-KR");
}

function dateTimeLabel(value: string): string {
  return new Date(value).toLocaleString("ko-KR");
}

function StatusBadge({ status }: { status: StoreStatus }) {
  return (
    <span
      className={
        status === "INACTIVE"
          ? "rounded-md bg-destructive/10 px-2 py-0.5 text-xs font-bold text-destructive"
          : "rounded-md bg-muted px-2 py-0.5 text-xs font-bold text-secondary-foreground"
      }
    >
      {STATUS_LABELS[status]}
    </span>
  );
}

export function StoreManagePage() {
  const [keywordInput, setKeywordInput] = useState("");
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState<StatusFilter>("ALL");
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<PageResponse<AdminStoreSummary> | null>(null);
  const [error, setError] = useState<string | null>(null);

  const [detail, setDetail] = useState<AdminStoreDetail | null>(null);
  const [suspendOpen, setSuspendOpen] = useState(false);
  const [resumeOpen, setResumeOpen] = useState(false);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  // 늦게 도착한 이전 요청이 최신 결과를 덮지 않도록 마지막 요청만 반영한다.
  const listRequest = useRef(0);
  const detailRequest = useRef(0);

  const loadList = useCallback(() => {
    const request = ++listRequest.current;
    getStoreList({ keyword, status: status === "ALL" ? null : status, page })
      .then((data) => {
        if (request !== listRequest.current) return;
        setResult(data);
        setError(null);
      })
      .catch(() => {
        if (request === listRequest.current) setError("업체 목록을 불러오지 못했어요.");
      });
  }, [keyword, status, page]);

  useEffect(() => {
    loadList();
  }, [loadList]);

  // 불러오지 못하면 false. 이전 상태를 남기지 않도록 상세를 닫는다.
  const openDetail = async (storeId: number): Promise<boolean> => {
    const request = ++detailRequest.current;
    try {
      const data = await getStore(storeId);
      if (request === detailRequest.current) setDetail(data);
      return true;
    } catch {
      if (request === detailRequest.current) {
        setDetail(null);
        toast("업체 정보를 불러오지 못했어요.");
      }
      return false;
    }
  };

  const search = (e: FormEvent) => {
    e.preventDefault();
    setPage(0);
    setKeyword(keywordInput);
  };

  // 409 는 다른 관리자가 먼저 처리한 경우라 서버 문구를 보이고 최신 상태로 다시 불러온다.
  const run = async (storeId: number, action: () => Promise<void>, doneMessage: string) => {
    setBusy(true);
    setActionError(null);
    try {
      await action();
      toast(doneMessage);
    } catch (e) {
      if (isApiError(e) && e.status === 409) {
        toast(e.message);
      } else {
        setActionError("처리하지 못했어요. 잠시 뒤 다시 시도해 주세요.");
        setBusy(false);
        return;
      }
    }
    setSuspendOpen(false);
    setResumeOpen(false);
    setReason("");
    setBusy(false);
    loadList();
    await openDetail(storeId);
  };

  const suspend = (e: FormEvent) => {
    e.preventDefault();
    if (!detail) return;
    return run(detail.store.id, () => suspendStore(detail.store.id, reason.trim()), "정지했어요");
  };

  const resume = () => {
    if (!detail) return;
    return run(detail.store.id, () => resumeStore(detail.store.id), "정지를 풀었어요");
  };

  const counts = detail
    ? (Object.keys(LEAFLET_PHASE_LABELS) as LeafletPhase[]).flatMap((phase) => {
        const count = detail.leafletCounts[phase];
        return count ? [[phase, count] as const] : [];
      })
    : [];

  return (
    <AdminLayout>
      <div className="flex flex-col gap-1">
        <h1 className="text-[26px] font-bold">업체 관리</h1>
        <span className="text-sm text-muted-foreground">
          가게를 찾아 정보를 확인하고 이용을 정지하거나 풀어요
        </span>
      </div>

      <div className="flex flex-wrap items-end gap-3">
        <form onSubmit={search} className="flex min-w-0 flex-1 gap-2 sm:max-w-md">
          <Input
            value={keywordInput}
            onChange={(e) => setKeywordInput(e.target.value)}
            placeholder="가게 이름 또는 사업자번호"
            aria-label="가게 검색"
          />
          <Button type="submit" variant="outline">
            검색
          </Button>
        </form>
        <div className="w-60">
          <SegmentedControl
            label="상태"
            value={status}
            options={STATUS_OPTIONS}
            onChange={(value) => {
              setPage(0);
              setStatus(value);
            }}
          />
        </div>
      </div>

      {error && <ErrorAlert message={error} />}

      {result && (
        <div className="flex flex-col gap-3">
          <div className="rounded-xl border">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>이름</TableHead>
                  <TableHead>사업자번호</TableHead>
                  <TableHead>대표자</TableHead>
                  <TableHead>주소</TableHead>
                  <TableHead>상태</TableHead>
                  <TableHead>등록일</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {result.content.map((row) => (
                  <TableRow
                    key={row.id}
                    tabIndex={0}
                    onClick={() => void openDetail(row.id)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") void openDetail(row.id);
                    }}
                    className="cursor-pointer"
                  >
                    <TableCell className="font-medium">{row.name}</TableCell>
                    <TableCell>{row.businessNo}</TableCell>
                    <TableCell>{row.ceoName}</TableCell>
                    <TableCell>{row.roadAddress}</TableCell>
                    <TableCell>
                      <StatusBadge status={row.status} />
                    </TableCell>
                    <TableCell>{dateLabel(row.createdAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            {result.content.length === 0 && <EmptyState title="조건에 맞는 업체가 없어요" />}
          </div>
          <Pager
            page={result.page}
            totalPages={result.totalPages}
            totalElements={result.totalElements}
            onChange={setPage}
          />
        </div>
      )}

      <Dialog open={detail !== null} onOpenChange={(open) => !open && setDetail(null)}>
        <DialogContent size="md">
          {detail && (
            <>
              <DialogHeader>
                <DialogTitle className="flex items-center gap-2">
                  {detail.store.name}
                  <StatusBadge status={detail.store.status} />
                </DialogTitle>
                <DialogDescription>등록일 {dateLabel(detail.createdAt)}</DialogDescription>
              </DialogHeader>
              <DialogBody className="space-y-5">
                {detail.store.status === "INACTIVE" && (
                  <div className="rounded-lg bg-destructive/10 p-3 text-sm text-destructive">
                    <p className="font-bold">정지 사유</p>
                    <p className="whitespace-pre-line">{detail.suspendReason ?? "기록 없음"}</p>
                    {detail.suspendedAt && (
                      <p className="mt-1 text-xs">{dateTimeLabel(detail.suspendedAt)}</p>
                    )}
                  </div>
                )}
                <dl className="grid grid-cols-[88px_1fr] gap-x-3 gap-y-2 text-sm">
                  <dt className="text-muted-foreground">사업자번호</dt>
                  <dd>{detail.store.businessNo}</dd>
                  <dt className="text-muted-foreground">대표자</dt>
                  <dd>{detail.store.ceoName}</dd>
                  <dt className="text-muted-foreground">전화</dt>
                  <dd>{detail.store.phone}</dd>
                  {detail.store.businessHours && (
                    <>
                      <dt className="text-muted-foreground">영업시간</dt>
                      <dd className="whitespace-pre-line">{detail.store.businessHours}</dd>
                    </>
                  )}
                  <dt className="text-muted-foreground">주소</dt>
                  <dd>
                    ({detail.store.zipCode}) {detail.store.roadAddress}
                    {detail.store.addressDetail && ` ${detail.store.addressDetail}`}
                  </dd>
                </dl>
                <dl className="grid grid-cols-[88px_1fr] gap-x-3 gap-y-2 border-t pt-4 text-sm">
                  <dt className="text-muted-foreground">사장님</dt>
                  <dd>{detail.ownerName}</dd>
                  <dt className="text-muted-foreground">이메일</dt>
                  <dd className="break-all">{detail.ownerEmail}</dd>
                  <dt className="text-muted-foreground">휴대폰</dt>
                  <dd>{detail.ownerPhone ?? "-"}</dd>
                </dl>
                {detail.otherStores.length > 0 && (
                  <div className="border-t pt-4 text-sm">
                    <p className="mb-2 text-muted-foreground">같은 사장님의 다른 가게</p>
                    <ul className="flex flex-col gap-1">
                      {detail.otherStores.map((other) => (
                        <li key={other.id}>
                          <button
                            type="button"
                            onClick={() => void openDetail(other.id)}
                            className="flex min-h-10 w-full cursor-pointer items-center gap-2 rounded-md px-2 text-left hover:bg-muted"
                          >
                            <span className="truncate font-medium">{other.name}</span>
                            <StatusBadge status={other.status} />
                          </button>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
                <div className="border-t pt-4 text-sm">
                  <p className="mb-2 text-muted-foreground">전단</p>
                  {counts.length === 0 ? (
                    <p>올린 전단이 없어요</p>
                  ) : (
                    <ul className="flex flex-wrap gap-2">
                      {counts.map(([phase, count]) => (
                        <li key={phase} className="rounded-md bg-muted px-2.5 py-1">
                          {LEAFLET_PHASE_LABELS[phase]} {count}
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
                {actionError && !suspendOpen && <ErrorAlert message={actionError} />}
              </DialogBody>
              <DialogFooter>
                <Button variant="outline" onClick={() => setDetail(null)}>
                  닫기
                </Button>
                {detail.store.status === "ACTIVE" ? (
                  <Button
                    variant="destructive"
                    onClick={() => {
                      setActionError(null);
                      setSuspendOpen(true);
                    }}
                  >
                    정지
                  </Button>
                ) : (
                  <Button
                    onClick={() => {
                      setActionError(null);
                      setResumeOpen(true);
                    }}
                  >
                    정지 해제
                  </Button>
                )}
              </DialogFooter>
            </>
          )}
        </DialogContent>
      </Dialog>

      <FormDialog
        open={suspendOpen}
        onOpenChange={(open) => {
          setSuspendOpen(open);
          if (!open) setReason("");
        }}
        title="업체 정지"
        description="정지하면 전단이 이웃에게 보이지 않고 사장님은 새 전단을 올릴 수 없어요."
        dirty={reason.length > 0}
        onSubmit={suspend}
        submitLabel="정지"
        submitting={busy}
        submitDisabled={!reason.trim()}
        error={actionError}
      >
        <FormField id="suspend-reason" label="정지 사유" required>
          <Textarea
            id="suspend-reason"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            maxLength={REASON_MAX_LENGTH}
          />
        </FormField>
      </FormDialog>

      <ConfirmDialog
        open={resumeOpen}
        onOpenChange={setResumeOpen}
        title="정지를 풀까요?"
        description="전단이 다시 이웃에게 보이고 사장님이 전단을 올릴 수 있어요."
        confirmLabel="정지 해제"
        busy={busy}
        onConfirm={resume}
      />
    </AdminLayout>
  );
}
