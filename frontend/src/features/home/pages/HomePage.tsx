import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ChevronDown, MapPin, Search } from "lucide-react";
import { toast } from "sonner";
import { UserLayout } from "@/components/layout/UserLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { CategoryTiles } from "@/features/leaflets/components/CategoryTiles";
import { LeafletCard } from "@/features/leaflets/components/LeafletCard";
import { getCategories, getNearbyLeaflets, setLeafletSaved } from "@/features/leaflets/api";
import type { Category, LeafletCardItem, LeafletSort } from "@/features/leaflets/types";
import { RegionPicker } from "@/features/region/components/RegionPicker";
import { useCurrentRegion, useRegionStore } from "@/features/region/useRegionStore";
import { regionLabel } from "@/features/region/regions";
import { useIsAuthenticated, useIsMerchant } from "@/hooks/useAuth";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

const SORTS: { value: LeafletSort; label: string }[] = [
  { value: "due", label: "마감 임박순" },
  { value: "near", label: "가까운순" },
];

function SearchBox({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  return (
    <label className="flex h-[50px] items-center gap-2.5 rounded-[14px] bg-muted px-4 md:h-12 md:rounded-full">
      <Search className="size-5 text-muted-foreground" aria-hidden />
      <span className="sr-only">혜택 검색</span>
      <input
        type="search"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder="찾는 게 있나요? 예: 필라테스 체험, 계란 특가"
        className="min-w-0 flex-1 bg-transparent text-base outline-none"
      />
    </label>
  );
}

export function HomePage() {
  const navigate = useNavigate();
  const isAuthenticated = useIsAuthenticated();
  const isMerchant = useIsMerchant();
  const region = useCurrentRegion();
  const regions = useRegionStore((s) => s.regions);
  const selectRegion = useRegionStore((s) => s.select);

  const [categories, setCategories] = useState<Category[]>([]);
  const [leaflets, setLeaflets] = useState<LeafletCardItem[] | null>(null);
  const [categoryCode, setCategoryCode] = useState<string | null>(null);
  const [sort, setSort] = useState<LeafletSort>("due");
  const [keyword, setKeyword] = useState("");
  const [regionOpen, setRegionOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getCategories()
      .then(setCategories)
      .catch(() => setError("업종을 불러오지 못했어요."));
  }, []);

  useEffect(() => {
    let ignore = false;
    getNearbyLeaflets({ region, categoryCode, keyword, sort })
      .then((rows) => {
        if (!ignore) {
          setLeaflets(rows);
          setError(null);
        }
      })
      .catch(() => {
        if (!ignore) setError("혜택을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요.");
      });
    return () => {
      ignore = true;
    };
  }, [region, categoryCode, keyword, sort]);

  // 보기는 로그인 없이 되지만 저장은 로그인이 필요하다(기획서 7.1).
  const toggleSave = async (leaflet: LeafletCardItem) => {
    if (!isAuthenticated) {
      toast("저장하려면 로그인해 주세요.");
      navigate(ROUTES.login);
      return;
    }
    const saved = !leaflet.saved;
    await setLeafletSaved(leaflet.id, saved);
    setLeaflets(
      (rows) => rows?.map((row) => (row.id === leaflet.id ? { ...row, saved } : row)) ?? rows,
    );
  };

  const categoryByCode = new Map(categories.map((category) => [category.code, category]));
  const selectedCategory = categoryCode ? categoryByCode.get(categoryCode) : undefined;

  return (
    <UserLayout headerCenter={<SearchBox value={keyword} onChange={setKeyword} />}>
      <section className="flex flex-col gap-4 md:flex-row md:flex-wrap md:items-end md:justify-between">
        <div className="flex flex-col gap-2.5">
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => setRegionOpen((open) => !open)}
              aria-expanded={regionOpen}
              className="flex min-h-11 cursor-pointer items-center gap-1.5 rounded-full bg-brand-soft pr-4 pl-3 text-base font-bold text-brand-strong"
            >
              <MapPin className="size-[18px] text-point" strokeWidth={2.2} aria-hidden />
              {regionLabel(region)}
              <span className="hidden font-medium underline md:inline">
                {regionOpen ? "닫기" : "동네 바꾸기"}
              </span>
              <ChevronDown className="size-4 md:hidden" strokeWidth={2.4} aria-hidden />
            </button>
            {regions.length > 1 &&
              regions.map((r, index) =>
                r.code === region.code ? null : (
                  <button
                    key={r.code}
                    type="button"
                    onClick={() => selectRegion(index)}
                    className="min-h-11 cursor-pointer rounded-full border px-4 text-[15px] font-medium hover:bg-muted"
                  >
                    {r.dong} 보기
                  </button>
                ),
              )}
          </div>
          <h1 className="text-[22px] leading-snug font-bold md:text-[30px]">
            {region.dong} 이웃님, 지금 받을 수 있는 혜택이{" "}
            <span className="text-point">{leaflets?.length ?? 0}개</span> 있어요
          </h1>
        </div>
        <div className="md:hidden">
          <SearchBox value={keyword} onChange={setKeyword} />
        </div>
        <div
          role="group"
          aria-label="정렬"
          className="flex gap-1 self-start rounded-full bg-[#F1F1EE] p-1 md:self-auto"
        >
          {SORTS.map((option) => (
            <button
              key={option.value}
              type="button"
              onClick={() => setSort(option.value)}
              aria-pressed={sort === option.value}
              className={cn(
                "min-h-10 cursor-pointer rounded-full px-4 text-[15px]",
                sort === option.value
                  ? "bg-background font-bold"
                  : "font-medium text-muted-foreground",
              )}
            >
              {option.label}
            </button>
          ))}
        </div>
      </section>

      {regionOpen && <RegionPicker onClose={() => setRegionOpen(false)} />}

      <CategoryTiles categories={categories} value={categoryCode} onChange={setCategoryCode} />

      {error && <ErrorAlert message={error} />}

      <div className="flex flex-col gap-8 md:flex-row md:flex-wrap md:items-start">
        <div className="min-w-0 md:flex-[999_1_560px]">
          {leaflets !== null && leaflets.length === 0 ? (
            <div className="flex flex-col items-center gap-2 rounded-[18px] border border-dashed border-input px-6 py-12 text-center">
              <span className="text-lg font-bold">
                {keyword.trim()
                  ? "찾는 혜택이 없어요"
                  : selectedCategory
                    ? `아직 ${selectedCategory.name} 전단이 없어요`
                    : "아직 이 동네 전단이 없어요"}
              </span>
              <span className="text-[15px] text-muted-foreground">
                다른 업종이나 동네도 둘러보세요.
              </span>
            </div>
          ) : (
            <div className="grid gap-3 md:grid-cols-[repeat(auto-fill,minmax(250px,1fr))] md:gap-6">
              {leaflets?.map((leaflet) => (
                <LeafletCard
                  key={leaflet.id}
                  leaflet={leaflet}
                  category={categoryByCode.get(leaflet.categoryCode)}
                  onToggleSave={toggleSave}
                />
              ))}
            </div>
          )}
        </div>

        {(!isAuthenticated || isMerchant) && (
          <aside className="flex flex-col gap-2.5 rounded-[18px] bg-brand p-7 md:flex-[1_1_280px]">
            <h2 className="text-lg font-bold">사장님, 전단 사진 한 장이면 끝나요</h2>
            <p className="text-[15px] leading-relaxed text-[#3A3328]">
              전단 사진을 올리고 혜택과 기간만 적으면 이웃에게 보여드려요. 등록은 무료예요.
            </p>
            <Link
              to={isMerchant ? ROUTES.ownerLeafletNew : ROUTES.login}
              className="flex min-h-12 items-center self-start rounded-full bg-primary px-[18px] text-base font-bold text-primary-foreground"
            >
              무료로 전단 올리기
            </Link>
          </aside>
        )}
      </div>
    </UserLayout>
  );
}
