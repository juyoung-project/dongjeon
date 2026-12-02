import { useState, type FormEventHandler, type ReactNode } from "react";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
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
import { ErrorAlert } from "@/components/common/ErrorAlert";

interface FormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: ReactNode;
  description?: ReactNode;
  size?: "sm" | "md" | "lg";
  // 고친 내용이 있으면 닫기 전에 버릴지 묻는다.
  dirty: boolean;
  onSubmit: FormEventHandler<HTMLFormElement>;
  submitLabel: string;
  submittingLabel?: string;
  submitting?: boolean;
  submitDisabled?: boolean;
  cancelLabel?: string;
  error?: string | null;
  children: ReactNode;
}

// 입력 모달 공통 틀. 바깥을 눌러도 닫히지 않고, 닫기·Esc·취소는 모두 같은 확인을 거친다.
export function FormDialog({
  open,
  onOpenChange,
  title,
  description,
  size = "sm",
  dirty,
  onSubmit,
  submitLabel,
  submittingLabel,
  submitting = false,
  submitDisabled = false,
  cancelLabel = "취소",
  error,
  children,
}: FormDialogProps) {
  const [confirmingDiscard, setConfirmingDiscard] = useState(false);

  const requestClose = () => {
    if (dirty && !submitting) {
      setConfirmingDiscard(true);
      return;
    }
    onOpenChange(false);
  };

  return (
    <>
      <Dialog
        open={open}
        onOpenChange={(next) => {
          if (next) onOpenChange(true);
          else requestClose();
        }}
      >
        <DialogContent size={size} mobileFullScreen onInteractOutside={(e) => e.preventDefault()}>
          <DialogHeader>
            <DialogTitle>{title}</DialogTitle>
            {description && <DialogDescription>{description}</DialogDescription>}
          </DialogHeader>
          <form onSubmit={onSubmit} className="flex min-h-0 flex-1 flex-col" noValidate>
            <DialogBody className="space-y-6">
              {error && <ErrorAlert message={error} />}
              {children}
            </DialogBody>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={requestClose}>
                {cancelLabel}
              </Button>
              <Button type="submit" disabled={submitting || submitDisabled}>
                {submitting ? (submittingLabel ?? `${submitLabel} 중...`) : submitLabel}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      <AlertDialog open={confirmingDiscard} onOpenChange={setConfirmingDiscard}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>입력한 내용을 버릴까요?</AlertDialogTitle>
            <AlertDialogDescription>저장하지 않은 내용은 사라집니다.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>계속 입력</AlertDialogCancel>
            <AlertDialogAction
              variant="destructive"
              onClick={() => {
                setConfirmingDiscard(false);
                onOpenChange(false);
              }}
            >
              버리기
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  );
}
