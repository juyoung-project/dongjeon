import { useEffect, useState } from "react";
import { Loader2 } from "lucide-react";
import { toast } from "sonner";
import { OwnerLayout } from "@/components/layout/OwnerLayout";
import { EmptyState } from "@/components/common/EmptyState";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { StoreForm } from "@/features/owner/components/StoreForm";
import { getMyStore, updateMyStore } from "@/features/owner/api";
import type { StoreDetail, StoreUpdateRequest } from "@/features/owner/types";
import { isApiError } from "@/api/errors";

const STORE_NOT_FOUND_CODE = "S404";

// 사장님이 자기 가게 정보를 확인하고 고치는 화면
export function StoreEditPage() {
  const [store, setStore] = useState<StoreDetail | null>(null);
  const [notFound, setNotFound] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getMyStore()
      .then(setStore)
      .catch((e: unknown) => {
        if (isApiError(e) && e.code === STORE_NOT_FOUND_CODE) {
          setNotFound(true);
        } else {
          setError("가게 정보를 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.");
        }
      });
  }, []);

  const onSubmit = async (values: StoreUpdateRequest) => {
    await updateMyStore(values);
    setStore((prev) => (prev ? { ...prev, ...values } : prev));
    toast.success("가게 정보를 저장했어요");
  };

  let content;
  if (notFound) {
    content = (
      <EmptyState
        title="등록된 가게가 없어요"
        description="가게를 등록한 사장님 계정에서만 가게 정보를 고칠 수 있어요."
      />
    );
  } else if (error) {
    content = <ErrorAlert message={error} />;
  } else if (!store) {
    content = (
      <Loader2
        aria-label="불러오는 중"
        className="mx-auto size-6 animate-spin text-muted-foreground"
      />
    );
  } else {
    content = <StoreForm mode="edit" defaultValues={store} onSubmit={onSubmit} />;
  }

  return (
    <OwnerLayout storeName={store?.name} suspended={store?.status === "INACTIVE"}>
      <div className="mx-auto w-full max-w-lg space-y-6">
        <div className="space-y-1">
          <h1 className="text-2xl font-bold tracking-tight">가게 정보</h1>
          <p className="text-sm text-muted-foreground">
            이름, 연락처, 영업시간, 주소를 고칠 수 있어요.
          </p>
        </div>
        {content}
      </div>
    </OwnerLayout>
  );
}
