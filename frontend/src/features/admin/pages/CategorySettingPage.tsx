import { useCallback, useEffect, useState, type FormEvent } from "react";
import { toast } from "sonner";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { FormDialog } from "@/components/form/FormDialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  changeCategoryActive,
  changeCategoryName,
  changeCategoryOrder,
  createCategory,
  getCategoryList,
} from "@/features/admin/api";
import type { AdminCategory } from "@/features/admin/types";
import { isApiError } from "@/api/errors";

const NAME_MAX = 10;
const CODE_MAX = 20;
// 백엔드 CategoryCreateRequest 와 같은 규칙
const CODE_PATTERN = /^[a-z][a-z0-9_]{1,19}$/;

const actionClass =
  "min-h-10 shrink-0 cursor-pointer rounded-full border px-3.5 text-sm font-medium disabled:opacity-50";

// 업종 추가·이름·순서·숨기기. 코드는 화면 색과 필터 주소가 참조해 만든 뒤 바꾸지 않는다.
export function CategorySettingPage() {
  const [categories, setCategories] = useState<AdminCategory[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [renaming, setRenaming] = useState<AdminCategory | null>(null);
  const [newName, setNewName] = useState("");

  const load = useCallback(() => {
    getCategoryList()
      .then((rows) => {
        setCategories(rows);
        setError(null);
      })
      .catch(() => setError("업종을 불러오지 못했습니다."));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  // 실패하면 서버 목록으로 되돌린다.
  const run = async (action: () => Promise<void>) => {
    setBusy(true);
    try {
      await action();
      return true;
    } catch (e) {
      toast(isApiError(e) && e.status === 409 ? e.message : "바꾸지 못했습니다.");
      return false;
    } finally {
      setBusy(false);
      load();
    }
  };

  const add = async (e: FormEvent) => {
    e.preventDefault();
    if (!CODE_PATTERN.test(code) || !name.trim()) return;
    if (await run(() => createCategory(code, name.trim()))) {
      setCode("");
      setName("");
    }
  };

  const move = (index: number, offset: number) => {
    if (!categories) return;
    const ids = categories.map((category) => category.id);
    [ids[index], ids[index + offset]] = [ids[index + offset], ids[index]];
    void run(() => changeCategoryOrder(ids));
  };

  const codeInvalid = code !== "" && !CODE_PATTERN.test(code);

  return (
    <AdminLayout>
      <div className="flex flex-col gap-1">
        <h1 className="text-[26px] font-bold">업종 설정</h1>
        <span className="text-sm text-muted-foreground">
          숨긴 업종은 새 전단에서 고를 수 없고, 올라간 전단은 그대로 보입니다
        </span>
      </div>
      {error && <ErrorAlert message={error} />}

      {categories && (
        <ul className="flex flex-col rounded-[14px] border">
          {categories.map((category, index) => (
            <li
              key={category.id}
              className="flex flex-col gap-2 border-b px-4 py-3 last:border-b-0 md:flex-row md:items-center md:justify-between"
            >
              <span className="flex flex-wrap items-center gap-2">
                <span className="font-bold">{category.name}</span>
                <span className="text-xs text-muted-foreground">{category.code}</span>
                {!category.active && (
                  <span className="rounded-md bg-muted px-2 py-0.5 text-xs text-secondary-foreground">
                    숨김
                  </span>
                )}
                <span className="text-xs text-muted-foreground">
                  게시 중 {category.liveLeafletCount}
                </span>
              </span>
              <span className="flex flex-wrap gap-1.5">
                <button
                  type="button"
                  disabled={busy || index === 0}
                  onClick={() => move(index, -1)}
                  aria-label={`${category.name} 위로`}
                  className={actionClass}
                >
                  ↑
                </button>
                <button
                  type="button"
                  disabled={busy || index === categories.length - 1}
                  onClick={() => move(index, 1)}
                  aria-label={`${category.name} 아래로`}
                  className={actionClass}
                >
                  ↓
                </button>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => {
                    setRenaming(category);
                    setNewName(category.name);
                  }}
                  className={actionClass}
                >
                  이름 바꾸기
                </button>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() =>
                    void run(() => changeCategoryActive(category.id, !category.active))
                  }
                  className={actionClass}
                >
                  {category.active ? "숨기기" : "보이기"}
                </button>
              </span>
            </li>
          ))}
        </ul>
      )}

      <section className="flex flex-col gap-3">
        <h2 className="text-[17px] font-bold">업종 추가</h2>
        <form onSubmit={(e) => void add(e)} className="flex flex-col gap-2 md:flex-row">
          <Input
            value={code}
            onChange={(e) => setCode(e.target.value.trim())}
            maxLength={CODE_MAX}
            placeholder="코드 (영문 소문자, 예: cafe)"
            aria-label="코드"
            aria-invalid={codeInvalid}
          />
          <Input
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={NAME_MAX}
            placeholder="이름"
            aria-label="이름"
          />
          <Button
            type="submit"
            disabled={busy || !CODE_PATTERN.test(code) || !name.trim()}
            className="min-h-11"
          >
            추가
          </Button>
        </form>
        {codeInvalid && (
          <span className="text-[13px] text-destructive">
            코드는 영문 소문자로 시작하고 영문 소문자·숫자·_ 2~20자입니다
          </span>
        )}
      </section>

      <FormDialog
        open={renaming !== null}
        onOpenChange={(open) => {
          if (!open) setRenaming(null);
        }}
        title="업종 이름 바꾸기"
        dirty={renaming !== null && newName !== renaming.name}
        onSubmit={(e) => {
          e.preventDefault();
          if (!renaming || !newName.trim()) return;
          const id = renaming.id;
          void run(() => changeCategoryName(id, newName.trim())).then((ok) => {
            if (ok) setRenaming(null);
          });
        }}
        submitLabel="저장"
        submitting={busy}
        submitDisabled={!newName.trim()}
      >
        <Input
          value={newName}
          onChange={(e) => setNewName(e.target.value)}
          maxLength={NAME_MAX}
          aria-label="이름"
        />
      </FormDialog>
    </AdminLayout>
  );
}
