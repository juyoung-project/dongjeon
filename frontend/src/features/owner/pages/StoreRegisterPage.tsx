import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { OwnerLayout } from "@/components/layout/OwnerLayout";
import { StoreForm } from "@/features/owner/components/StoreForm";
import { createStore } from "@/features/owner/api";
import type { StoreCreateRequest } from "@/features/owner/types";
import { getMe } from "@/features/users/api";
import { useAuthStore } from "@/store/useAuthStore";
import { isApiError } from "@/api/errors";
import { ROUTES } from "@/lib/constants";

const ALREADY_CONVERTED_CODE = "SC409";

// 일반 회원이 가게를 등록해 사장님이 되는 화면
export function StoreRegisterPage() {
  const navigate = useNavigate();

  const onSubmit = async (values: StoreCreateRequest) => {
    try {
      await createStore(values);
    } catch (e) {
      // 다른 탭이나 재시도로 이미 전환된 경우, 현재 역할이 사장님·관리자면 가게 등록 화면을 벗어난다.
      if (!isApiError(e) || e.code !== ALREADY_CONVERTED_CODE) throw e;
      const me = await getMe();
      useAuthStore.getState().setRole(me.role);
      if (me.role === "MERCHANT" || me.role === "ADMIN") {
        navigate(ROUTES.owner, { replace: true });
        return;
      }
      throw e;
    }
    try {
      const me = await getMe();
      useAuthStore.getState().setRole(me.role);
    } catch {
      // 등록은 끝났으므로 다시 제출하지 않게 한다. 서버는 등록과 함께 역할을 사장님으로 바꾼다.
      useAuthStore.getState().setRole("MERCHANT");
    }
    toast("가게를 등록했어요. 이제 전단을 올릴 수 있어요.");
    navigate(ROUTES.owner, { replace: true });
  };

  return (
    <OwnerLayout>
      <div className="mx-auto w-full max-w-lg space-y-6">
        <div className="space-y-1">
          <h1 className="text-2xl font-bold tracking-tight">가게 등록</h1>
          <p className="text-sm text-muted-foreground">
            가게를 등록하면 사장님 센터에서 전단을 올릴 수 있어요.
          </p>
        </div>
        <StoreForm mode="create" onSubmit={onSubmit} />
      </div>
    </OwnerLayout>
  );
}
