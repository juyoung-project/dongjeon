import { useCallback, useEffect, useState } from "react";
import { Outlet } from "react-router-dom";
import { OwnerLayout } from "@/components/layout/OwnerLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { FullPageSpinner } from "@/components/common/FullPageSpinner";
import { getCurrentStoreOrNull } from "@/features/owner/api";
import { type OwnerStoreContext, useOwnerStoreContext } from "@/features/owner/ownerStoreContext";
import type { CurrentStore, StoreDetail } from "@/features/owner/types";
import { useOwnerStore } from "@/features/owner/useOwnerStore";

// 지금 가게를 사장님 센터에 들어올 때 한 번 불러와 아래 화면에 넘긴다. 화면을 옮길 때마다 다시 부르지 않는다.
// 가게를 바꾸면 key 가 바뀌어 새 가게로 다시 불러온다.
export function OwnerStoreOutlet() {
  const storeId = useOwnerStore((s) => s.storeId);
  return <OwnerStoreLoader key={storeId ?? "none"} />;
}

function OwnerStoreLoader() {
  // undefined: 불러오는 중
  const [current, setCurrent] = useState<CurrentStore | null | undefined>(undefined);
  const [error, setError] = useState(false);

  useEffect(() => {
    let ignore = false;
    getCurrentStoreOrNull()
      .then((result) => {
        if (!ignore) setCurrent(result);
      })
      .catch(() => {
        if (!ignore) setError(true);
      });
    return () => {
      ignore = true;
    };
  }, []);

  const changeStore = useCallback((store: StoreDetail) => {
    setCurrent((prev) =>
      prev
        ? {
            store,
            stores: prev.stores.map((row) =>
              row.id === store.id ? { ...row, name: store.name, status: store.status } : row,
            ),
          }
        : prev,
    );
  }, []);

  if (error) {
    return (
      <OwnerLayout>
        <ErrorAlert message="가게 정보를 불러오지 못했어요. 잠시 뒤 다시 열어 주세요." />
      </OwnerLayout>
    );
  }
  if (current === undefined) return <FullPageSpinner />;
  const context: OwnerStoreContext = { current, changeStore };
  return <Outlet context={context} />;
}

// 사장님 센터 메뉴 화면이 함께 쓰는 머리글. 메뉴를 옮겨도 머리글은 다시 그리지 않는다.
export function OwnerLayoutOutlet() {
  const context = useOwnerStoreContext();
  const store = context.current?.store;
  return (
    <OwnerLayout
      storeName={store?.name}
      stores={context.current?.stores}
      storeId={store?.id}
      suspended={store?.status === "INACTIVE"}
    >
      <Outlet context={context} />
    </OwnerLayout>
  );
}
