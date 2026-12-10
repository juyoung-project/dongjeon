import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { UserLayout } from "@/components/layout/UserLayout";
import { EmptyState } from "@/components/common/EmptyState";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { LeafletCard, LeafletCardSkeleton } from "@/features/leaflets/components/LeafletCard";
import { getCategoryList, getSavedLeafletList, unsaveLeaflet } from "@/features/leaflets/api";
import {
  type Category,
  type LeafletCardItem,
  type LeafletDetailLocationState,
  type SavedLeaflet,
} from "@/features/leaflets/types";
import { ROUTES, leafletDetailPath } from "@/lib/constants";

// 보이지 않는 전단의 사유(심사 상태, 가게 정지 등)는 이웃에게 드러내지 않고 종료 여부만 구분한다.
const statusLabelOf = (row: SavedLeaflet): string =>
  row.phase === "EXPIRED" ? "마감" : "게시 중단";

export function SavedLeafletsPage() {
  const navigate = useNavigate();
  const [rows, setRows] = useState<SavedLeaflet[] | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let ignore = false;
    getSavedLeafletList()
      .then((list) => {
        if (!ignore) setRows(list);
      })
      .catch(() => {
        if (!ignore) setError("저장한 전단을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.");
      });
    // 업종 이름은 사진 없는 카드의 보조 표시라 실패해도 목록은 보인다.
    getCategoryList()
      .then((list) => {
        if (!ignore) setCategories(list);
      })
      .catch(() => undefined);
    return () => {
      ignore = true;
    };
  }, []);

  // 먼저 지우고 실패하면 원래 자리에 되돌린다.
  const removeSaved = async (leaflet: LeafletCardItem) => {
    const index = rows?.findIndex((row) => row.leaflet.id === leaflet.id) ?? -1;
    const removed = rows?.[index];
    if (!removed) return;
    setRows((prev) => prev?.filter((row) => row.leaflet.id !== leaflet.id) ?? prev);
    try {
      await unsaveLeaflet(leaflet.id);
    } catch {
      setRows((prev) => {
        if (!prev || prev.some((row) => row.leaflet.id === leaflet.id)) return prev;
        const next = [...prev];
        next.splice(Math.min(index, next.length), 0, removed);
        return next;
      });
      toast("저장을 취소하지 못했어요. 잠시 뒤 다시 해 주세요.");
    }
  };

  const openLeaflet = (leaflet: LeafletCardItem) => {
    const state: LeafletDetailLocationState = { source: "SAVED", distanceM: leaflet.distanceM };
    navigate(leafletDetailPath(leaflet.id), { state });
  };

  const categoryByCode = new Map(categories.map((category) => [category.code, category]));

  return (
    <UserLayout>
      <div className="flex flex-col gap-1">
        <h1 className="text-[26px] leading-tight font-extrabold tracking-[-0.03em] md:text-[32px]">
          저장한 전단
        </h1>
        {rows !== null && rows.length > 0 && (
          <p className="text-[15px] text-muted-foreground md:text-base">{rows.length}개</p>
        )}
      </div>
      {error && <ErrorAlert message={error} />}
      {rows === null && !error && (
        <div className="grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 md:gap-x-5 md:gap-y-11">
          {Array.from({ length: 4 }, (_, index) => (
            <LeafletCardSkeleton key={index} />
          ))}
        </div>
      )}
      {rows !== null && rows.length === 0 && (
        <EmptyState
          title="아직 저장한 전단이 없어요"
          description="마음에 드는 전단의 하트를 누르면 여기에 모여요."
          action={
            <Link
              to={ROUTES.home}
              className="flex min-h-11 items-center rounded-full border px-4 text-[15px] font-medium hover:bg-muted"
            >
              전단 둘러보기
            </Link>
          }
        />
      )}
      {rows !== null && rows.length > 0 && (
        <div className="grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 md:gap-x-5 md:gap-y-11">
          {rows.map((row) => (
            <LeafletCard
              key={row.leaflet.id}
              leaflet={row.leaflet}
              category={categoryByCode.get(row.leaflet.categoryCode)}
              statusLabel={row.visible ? undefined : statusLabelOf(row)}
              onToggleSave={removeSaved}
              onOpen={openLeaflet}
            />
          ))}
        </div>
      )}
    </UserLayout>
  );
}
