import { useEffect, useRef, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ChevronLeft } from "lucide-react";
import { toast } from "sonner";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { FullPageSpinner } from "@/components/common/FullPageSpinner";
import { getCategoryList } from "@/features/leaflets/api";
import type { Category, LeafletPhase } from "@/features/leaflets/types";
import { useOwnerStoreContext } from "@/features/owner/ownerStoreContext";
import { getMyLeaflet, requestReview, updateLeaflet } from "@/features/owner/api";
import { LeafletForm, type PickedImage } from "@/features/owner/components/LeafletForm";
import type {
  LeafletImageSlot,
  LeafletSaveFields,
  MyLeafletDetail,
  StoreDetail,
} from "@/features/owner/types";
import { getOpenRegionList } from "@/features/region/api";
import type { Region } from "@/features/region/regions";
import { ROUTES } from "@/lib/constants";

// 서버가 수정을 받는 단계. 그 밖의 단계는 409 이므로 화면도 열지 않는다.
const EDITABLE_PHASES: LeafletPhase[] = ["DRAFT", "REJECTED", "SCHEDULED", "LIVE"];
// 이 단계에서 저장하면 서버가 곧바로 다시 심사 상태로 바꾼다.
const REREVIEW_PHASES: LeafletPhase[] = ["SCHEDULED", "LIVE"];

interface PageData {
  leaflet: MyLeafletDetail;
  categories: Category[];
  regions: Region[];
  store: StoreDetail;
}

// 화면 순서대로 슬롯을 만든다. newFileIndex 는 newImages(고른 순서의 새 파일) 안의 순번이다.
function toImageSlots(images: PickedImage[]): { slots: LeafletImageSlot[]; newImages: File[] } {
  const newImages: File[] = [];
  const slots = images.map((image): LeafletImageSlot => {
    if (image.kind === "existing") return { attachmentId: image.id };
    newImages.push(image.file);
    return { newFileIndex: newImages.length - 1 };
  });
  return { slots, newImages };
}

export function LeafletEditPage() {
  const navigate = useNavigate();
  const leafletId = Number(useParams().leafletId);
  const store = useOwnerStoreContext().current?.store ?? null;
  const [data, setData] = useState<PageData | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const decision = useRef<((confirmed: boolean) => void) | null>(null);

  useEffect(() => {
    // 전단은 지금 고른 가게에서 찾는다. 다른 가게의 전단이면 불러오지 못한 것으로 안내한다.
    if (!store) return;
    Promise.all([getMyLeaflet(store.id, leafletId), getCategoryList(), getOpenRegionList()])
      .then(([leaflet, categories, regions]) => {
        if (!EDITABLE_PHASES.includes(leaflet.phase)) {
          toast("이 상태의 전단은 고칠 수 없어요.");
          navigate(ROUTES.owner, { replace: true });
          return;
        }
        setData({ leaflet, categories, regions, store });
      })
      .catch(() => setLoadError("전단을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요."));
  }, [leafletId, navigate, store]);

  const askConfirm = () =>
    new Promise<boolean>((resolve) => {
      decision.current = resolve;
      setConfirmOpen(true);
    });

  const closeConfirm = (open: boolean) => {
    setConfirmOpen(open);
    if (!open) {
      decision.current?.(false);
      decision.current = null;
    }
  };

  const submit = async (values: LeafletSaveFields, images: PickedImage[], wantsReview: boolean) => {
    if (!data) return;
    const rereview = REREVIEW_PHASES.includes(data.leaflet.phase);
    if (rereview && !(await askConfirm())) return;
    const { slots, newImages } = toImageSlots(images);
    setSubmitting(true);
    try {
      await updateLeaflet(data.store.id, leafletId, { ...values, images: slots }, newImages);
      if (wantsReview && !rereview) await requestReview(data.store.id, leafletId);
      toast(
        rereview || wantsReview ? "심사를 요청했어요. 승인되면 알려드려요." : "임시 저장했어요.",
      );
      navigate(ROUTES.owner);
    } finally {
      setSubmitting(false);
    }
  };

  const rereview = data ? REREVIEW_PHASES.includes(data.leaflet.phase) : false;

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
            <span className="text-lg font-bold md:hidden">전단 고치기</span>
          </Link>
        </div>
      </header>

      <main className="mx-auto flex max-w-[1200px] flex-col gap-5 px-5 pt-5 pb-10 md:px-8 md:pt-12 md:pb-26">
        <div className="flex flex-col gap-1">
          <h1 className="text-lg font-bold md:text-[28px]">전단 내용을 고쳐 주세요</h1>
          <span className="text-sm text-muted-foreground md:text-[15px]">
            {rereview
              ? '게시 중인 전단은 저장하면 다시 심사를 받아요. 끝나는 날짜만 늘리려면 내 전단의 "기간 연장"을 써 주세요.'
              : "사진은 5장까지 올릴 수 있어요."}
          </span>
        </div>

        {!store && <ErrorAlert message="등록된 가게가 없어요." />}
        {loadError && <ErrorAlert message={loadError} />}
        {store && !data && !loadError && <FullPageSpinner />}
        {data && (
          <LeafletForm
            initial={data.leaflet}
            store={data.store}
            categories={data.categories}
            regions={data.regions}
            submitting={submitting}
            onSubmit={submit}
          />
        )}
      </main>

      <ConfirmDialog
        open={confirmOpen}
        onOpenChange={closeConfirm}
        title="다시 심사를 받아요"
        description="저장하면 다시 심사를 받고, 그동안 이웃에게 보이지 않아요. 반려되면 고쳐서 다시 요청해야 해요."
        confirmLabel="저장하기"
        onConfirm={() => {
          decision.current?.(true);
          decision.current = null;
        }}
      />
    </div>
  );
}
