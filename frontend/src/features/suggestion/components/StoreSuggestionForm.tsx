import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { createStoreSuggestion } from "@/features/suggestion/api";
import { isApiError } from "@/api/errors";
import { ROUTES } from "@/lib/constants";

const NAME_MAX = 50;
const MEMO_MAX = 200;

interface StoreSuggestionFormProps {
  regionCode: string;
  regionName: string;
}

// 전단이 없는 동네에서 가게를 추천받는다. 추천은 운영팀이 보고, 가게에는 전달되지 않는다.
export function StoreSuggestionForm({ regionCode, regionName }: StoreSuggestionFormProps) {
  const [storeName, setStoreName] = useState("");
  const [memo, setMemo] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const submit = async () => {
    if (!storeName.trim()) return;
    setSubmitting(true);
    try {
      await createStoreSuggestion({
        regionCode,
        storeName: storeName.trim(),
        memo: memo.trim() || null,
      });
      setStoreName("");
      setMemo("");
      toast("추천이 접수되었습니다.");
    } catch (e) {
      if (isApiError(e) && (e.status === 429 || e.status === 400)) toast(e.message);
      else toast("추천을 보내지 못했습니다. 잠시 후 다시 시도해주세요.");
    } finally {
      setSubmitting(false);
    }
  };

  // 사장님 가게 등록 화면은 로그인이 필요해, 열면 로그인 뒤 등록으로 이어진다.
  const copyOwnerLink = async () => {
    try {
      await navigator.clipboard.writeText(window.location.origin + ROUTES.ownerStoreNew);
      toast("사장님 가입 링크를 복사했습니다.");
    } catch {
      toast("링크를 복사하지 못했습니다.");
    }
  };

  return (
    <div className="flex w-full max-w-md flex-col gap-3 rounded-2xl border p-5 text-left">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          void submit();
        }}
        className="flex flex-col gap-2.5"
      >
        <span className="text-[15px] font-bold">{regionName} 가게 추천</span>
        <Input
          value={storeName}
          onChange={(e) => setStoreName(e.target.value)}
          maxLength={NAME_MAX}
          placeholder="가게 이름"
          aria-label="가게 이름"
        />
        <Input
          value={memo}
          onChange={(e) => setMemo(e.target.value)}
          maxLength={MEMO_MAX}
          placeholder="메모 (선택)"
          aria-label="메모"
        />
        <Button type="submit" disabled={submitting || !storeName.trim()} className="min-h-11">
          추천
        </Button>
      </form>
      <button
        type="button"
        onClick={() => void copyOwnerLink()}
        className="min-h-11 cursor-pointer text-sm text-muted-foreground underline underline-offset-4"
      >
        사장님 가입 링크 복사
      </button>
    </div>
  );
}
