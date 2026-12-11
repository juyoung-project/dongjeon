import { useState } from "react";
import { toast } from "sonner";
import { FormDialog } from "@/components/form/FormDialog";
import { Textarea } from "@/components/ui/textarea";
import { createIssue } from "@/features/leaflets/api";
import { ISSUE_REASON_LABELS, type IssueReason } from "@/features/leaflets/types";
import { isApiError } from "@/api/errors";
import { cn } from "@/lib/utils";

const ISSUE_REASONS = Object.keys(ISSUE_REASON_LABELS) as IssueReason[];
const DETAIL_MAX = 300;

interface IssueReportDialogProps {
  leafletId: number;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

// 잘못된 정보 알리기. 관리자가 확인한 뒤에만 전단이 내려가므로 알리는 것만으로는 전단이 바뀌지 않는다.
export function IssueReportDialog({ leafletId, open, onOpenChange }: IssueReportDialogProps) {
  const [reason, setReason] = useState<IssueReason | null>(null);
  const [detail, setDetail] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const detailMissing = reason === "ETC" && !detail.trim();

  const close = () => {
    setReason(null);
    setDetail("");
    setError(null);
    onOpenChange(false);
  };

  const submit = async () => {
    if (!reason || detailMissing) return;
    setSubmitting(true);
    setError(null);
    try {
      await createIssue(leafletId, { reason, detail: detail.trim() || null });
      toast("알려주셔서 고마워요. 확인 후 처리할게요.");
      close();
    } catch (e) {
      if (isApiError(e) && e.status === 409) {
        toast(e.message);
        close();
      } else {
        setError("보내지 못했어요. 잠시 뒤 다시 시도해 주세요.");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <FormDialog
      open={open}
      onOpenChange={(next) => (next ? onOpenChange(true) : close())}
      title="잘못된 정보 알리기"
      description="확인 후 전단을 내리거나 사장님께 고쳐 달라고 해요."
      dirty={reason !== null || detail.trim() !== ""}
      onSubmit={(e) => {
        e.preventDefault();
        void submit();
      }}
      submitLabel="보내기"
      submittingLabel="보내는 중"
      submitting={submitting}
      submitDisabled={!reason || detailMissing}
      error={error}
    >
      <fieldset className="flex flex-col gap-2">
        <legend className="mb-2 text-sm font-bold">무엇이 잘못됐나요?</legend>
        <div className="flex flex-wrap gap-2">
          {ISSUE_REASONS.map((value) => (
            <button
              key={value}
              type="button"
              onClick={() => setReason(value)}
              aria-pressed={reason === value}
              className={cn(
                "min-h-11 cursor-pointer rounded-full border px-4 text-[15px]",
                reason === value
                  ? "border-foreground bg-foreground font-bold text-background"
                  : "font-medium",
              )}
            >
              {ISSUE_REASON_LABELS[value]}
            </button>
          ))}
        </div>
      </fieldset>
      <div className="flex flex-col gap-1">
        <label className="flex flex-col gap-1.5">
          <span className="text-[13px] text-muted-foreground">
            자세한 내용 {reason === "ETC" ? "(필수)" : "(선택)"}
          </span>
          <Textarea
            value={detail}
            onChange={(e) => setDetail(e.target.value)}
            maxLength={DETAIL_MAX}
            placeholder="예: 가게 앞에 폐업 안내가 붙어 있어요"
          />
        </label>
        {detailMissing && (
          <span className="text-[13px] text-destructive">기타 사유는 내용을 적어주세요</span>
        )}
      </div>
    </FormDialog>
  );
}
