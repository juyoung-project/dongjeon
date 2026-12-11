import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ChevronLeft } from "lucide-react";
import { toast } from "sonner";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { getCategoryList } from "@/features/leaflets/api";
import type { Category } from "@/features/leaflets/types";
import { createLeaflet } from "@/features/owner/api";
import { useOwnerStoreContext } from "@/features/owner/ownerStoreContext";
import { LeafletForm, type PickedImage } from "@/features/owner/components/LeafletForm";
import type { LeafletSaveFields } from "@/features/owner/types";
import { getOpenRegionList } from "@/features/region/api";
import type { Region } from "@/features/region/regions";
import { ROUTES } from "@/lib/constants";

interface PageData {
  categories: Category[];
  regions: Region[];
}

export function LeafletUploadPage() {
  const navigate = useNavigate();
  const store = useOwnerStoreContext().current?.store ?? null;
  const [data, setData] = useState<PageData | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    Promise.all([getCategoryList(), getOpenRegionList()])
      .then(([categories, regions]) => setData({ categories, regions }))
      .catch(() => setLoadError("업종과 동네를 불러오지 못했어요. 잠시 뒤 다시 열어 주세요."));
  }, []);

  const submit = async (
    values: LeafletSaveFields,
    images: PickedImage[],
    requestReview: boolean,
  ) => {
    if (!store) {
      toast("등록된 가게가 없어요.");
      return;
    }
    const storeId = store.id;
    setSubmitting(true);
    try {
      await createLeaflet(
        storeId,
        { ...values, requestReview },
        images.flatMap((image) => (image.kind === "new" ? [image.file] : [])),
      );
      toast(requestReview ? "심사를 요청했어요. 승인되면 알려드려요." : "임시 저장했어요.");
      navigate(ROUTES.owner);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-svh bg-background">
      <header className="border-b pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex max-w-[1200px] flex-wrap items-center gap-4 px-3 py-2.5 md:px-6 md:py-3">
          <Link
            to={ROUTES.owner}
            className="flex min-h-11 items-center gap-1.5 px-2 font-medium md:px-0"
            aria-label="내 전단으로"
          >
            <ChevronLeft className="size-6 md:size-5" strokeWidth={2.2} aria-hidden />
            <span className="hidden md:inline">내 전단으로</span>
            <span className="text-lg font-bold md:hidden">전단 올리기</span>
          </Link>
        </div>
      </header>

      <main className="mx-auto flex max-w-[1200px] flex-col gap-5 px-5 pt-5 pb-10 md:px-8 md:pt-12 md:pb-26">
        <div className="flex flex-col gap-1">
          <h1 className="text-lg font-bold md:text-[28px]">전단 내용을 적어 주세요</h1>
          <span className="text-sm text-muted-foreground md:text-[15px]">
            이웃이 보기 쉽게 핵심만 짧게 적으면 돼요. 사진은 5장까지 올릴 수 있어요.
          </span>
        </div>

        {loadError && <ErrorAlert message={loadError} />}
        {data && (
          <LeafletForm
            store={store}
            categories={data.categories}
            regions={data.regions}
            submitting={submitting}
            onSubmit={submit}
          />
        )}
      </main>
    </div>
  );
}
