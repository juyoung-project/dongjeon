import { toast } from "sonner";
import { EmptyState } from "@/components/common/EmptyState";
import { StoreForm } from "@/features/owner/components/StoreForm";
import { updateMyStore } from "@/features/owner/api";
import { useOwnerStoreContext } from "@/features/owner/ownerStoreContext";
import type { StoreUpdateRequest } from "@/features/owner/types";

// 사장님이 자기 가게 정보를 확인하고 고치는 화면
export function StoreEditPage() {
  const { current, changeStore } = useOwnerStoreContext();
  const store = current?.store ?? null;

  const onSubmit = async (values: StoreUpdateRequest) => {
    if (!store) return;
    await updateMyStore(store.id, values);
    changeStore({ ...store, ...values });
    toast.success("가게 정보를 저장했어요");
  };

  let content;
  if (!store) {
    content = (
      <EmptyState
        title="등록된 가게가 없어요"
        description="가게를 등록한 사장님 계정에서만 가게 정보를 고칠 수 있어요."
      />
    );
  } else {
    content = <StoreForm mode="edit" defaultValues={store} onSubmit={onSubmit} />;
  }

  return (
    <div className="mx-auto w-full max-w-lg space-y-6">
      <div className="space-y-1">
        <h1 className="text-2xl font-bold tracking-tight">가게 정보</h1>
        <p className="text-sm text-muted-foreground">
          이름, 연락처, 영업시간, 주소를 고칠 수 있어요.
        </p>
      </div>
      {content}
    </div>
  );
}
