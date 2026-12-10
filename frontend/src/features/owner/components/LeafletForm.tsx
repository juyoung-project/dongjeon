import { useEffect, useRef, useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { isApiError } from "@/api/errors";
import type { Category } from "@/features/leaflets/types";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { LeafletImagePicker } from "@/features/owner/components/LeafletImagePicker";
import { RegionPicker } from "@/features/owner/components/RegionPicker";
import { MAX_LEAFLET_REGIONS, imageSrc, type PickedImage } from "@/features/owner/leafletInput";
import type { LeafletSaveFields, MyLeafletDetail, StoreDetail } from "@/features/owner/types";
import type { Region } from "@/features/region/regions";
import { todayString } from "@/lib/date";
import { cn } from "@/lib/utils";

export type { PickedImage };

// 서버 제한(leaflets 기간 최대 90일)과 같다.
const MAX_PERIOD_DAYS = 90;

// 길이 제한은 leaflets 컬럼 길이와 같다. 끝일이 오늘 이후인지는 심사 요청할 때만 본다.
const schema = z
  .object({
    categoryId: z.number({ error: "업종을 골라 주세요." }),
    title: z.string().trim().min(1, "혜택 제목을 적어 주세요.").max(40, "40자 이하로 적어 주세요."),
    summary: z
      .string()
      .trim()
      .min(1, "카드에 크게 보일 한 줄을 적어 주세요.")
      .max(20, "20자 이하로 적어 주세요."),
    description: z.string().trim().max(1000, "1000자 이하로 적어 주세요."),
    // 서버 패턴(^https?://.+)과 같다.
    linkUrl: z
      .string()
      .trim()
      .max(200, "200자 이하로 적어 주세요.")
      .refine((v) => v === "" || /^https?:\/\/.+/.test(v), {
        error: "http:// 또는 https:// 로 시작하는 주소를 적어 주세요.",
      }),
    startDate: z.string().min(1, "시작 날짜를 골라 주세요."),
    endDate: z.string().min(1, "끝나는 날짜를 꼭 넣어 주세요."),
    regionCodes: z
      .array(z.string())
      .max(MAX_LEAFLET_REGIONS, `동네는 최대 ${MAX_LEAFLET_REGIONS}곳까지 고를 수 있어요.`),
  })
  .refine((v) => !v.startDate || !v.endDate || v.startDate <= v.endDate, {
    message: "끝나는 날짜는 시작 날짜와 같거나 뒤여야 해요.",
    path: ["endDate"],
  })
  .refine((v) => !v.startDate || !v.endDate || v.endDate <= lastDateOf(v.startDate), {
    message: `혜택 기간은 최대 ${MAX_PERIOD_DAYS}일이에요.`,
    path: ["endDate"],
  });

type FormValues = z.infer<typeof schema>;

// 시작일을 포함해 MAX_PERIOD_DAYS 일째 되는 날(yyyy-MM-dd)
function lastDateOf(startDate: string): string {
  const [year, month, day] = startDate.split("-").map(Number);
  const last = new Date(Date.UTC(year, month - 1, day + MAX_PERIOD_DAYS - 1));
  return last.toISOString().slice(0, 10);
}

function FieldError({ message }: { message?: string }) {
  return message ? <p className="text-[13px] text-destructive">{message}</p> : null;
}

function Chip({
  active,
  onClick,
  children,
}: {
  active: boolean;
  onClick: () => void;
  children: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn(
        "h-10 cursor-pointer rounded-full border px-3.5 text-sm md:h-[42px] md:px-4",
        active ? "border-brand bg-brand font-bold" : "border-border bg-background font-medium",
      )}
    >
      {active ? `✓ ${children}` : children}
    </button>
  );
}

const inputClass =
  "h-[50px] w-full rounded-xl border bg-background px-3.5 text-base outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-invalid:border-destructive";

function toFormValues(
  initial: MyLeafletDetail | undefined,
  store: StoreDetail | null,
  regions: Region[],
): Partial<FormValues> {
  if (initial) {
    return {
      categoryId: initial.categoryId,
      title: initial.title,
      summary: initial.summary,
      description: initial.description ?? "",
      linkUrl: initial.linkUrl ?? "",
      startDate: initial.startDate,
      endDate: initial.endDate,
      // 서비스 지역에서 빠진 동네는 빼서 그대로 저장할 수 있게 한다.
      regionCodes: initial.regionCodes.filter((code) =>
        regions.some((region) => region.code === code),
      ),
    };
  }
  // 새 전단은 가게 동네가 서비스 지역일 때 그 동네를 먼저 골라 둔다.
  const storeRegion = regions.find((region) => region.code === store?.regionCode);
  return {
    title: "",
    summary: "",
    description: "",
    linkUrl: "",
    startDate: todayString(),
    endDate: "",
    regionCodes: storeRegion ? [storeRegion.code] : [],
  };
}

function toInitialImages(initial?: MyLeafletDetail): PickedImage[] {
  return (initial?.images ?? []).map((image) => ({
    kind: "existing",
    id: image.id,
    url: image.url,
  }));
}

interface LeafletFormProps {
  // 있으면 수정, 없으면 새 전단
  initial?: MyLeafletDetail;
  store: StoreDetail | null;
  categories: Category[];
  regions: Region[];
  submitting: boolean;
  // 실패하면 거부된 Promise 를 돌려준다. 오류 표시는 이 폼이 한다.
  onSubmit: (
    values: LeafletSaveFields,
    images: PickedImage[],
    requestReview: boolean,
  ) => Promise<void>;
}

export function LeafletForm({
  initial,
  store,
  categories,
  regions,
  submitting,
  onSubmit,
}: LeafletFormProps) {
  const [images, setImages] = useState<PickedImage[]>(() => toInitialImages(initial));
  const [imageError, setImageError] = useState<string | null>(null);
  const [serverError, setServerError] = useState<string | null>(null);
  const [resizing, setResizing] = useState(false);

  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: toFormValues(initial, store, regions),
  });

  const errorRef = useRef<HTMLDivElement>(null);
  // 폼이 길어 저장 실패 메시지가 화면 밖에 있을 수 있다.
  useEffect(() => {
    if (serverError) errorRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  }, [serverError]);

  const busy = submitting || isSubmitting || resizing;

  const submit = (requestReview: boolean) =>
    handleSubmit(async (values) => {
      setServerError(null);
      setImageError(null);
      if (requestReview) {
        let invalid = false;
        if (images.length === 0) {
          setImageError("심사를 받으려면 전단 사진을 올려 주세요.");
          invalid = true;
        }
        if (values.regionCodes.length === 0) {
          setError("regionCodes", { message: "심사를 받으려면 동네를 1곳 이상 골라 주세요." });
          invalid = true;
        }
        if (values.endDate < todayString()) {
          setError("endDate", { message: "끝나는 날짜가 이미 지났어요." });
          invalid = true;
        }
        if (invalid) return;
      }
      try {
        await onSubmit(
          {
            categoryId: values.categoryId,
            title: values.title,
            summary: values.summary,
            description: values.description || null,
            linkUrl: values.linkUrl || null,
            startDate: values.startDate,
            endDate: values.endDate,
            regionCodes: values.regionCodes,
          },
          images,
          requestReview,
        );
      } catch (e) {
        setServerError(
          isApiError(e) ? e.message : "저장하지 못했어요. 잠시 뒤 다시 시도해 주세요.",
        );
      }
    });

  const [title, summary, categoryId] = useWatch({
    control,
    name: ["title", "summary", "categoryId"],
  });
  const categoryOf = categories.find((category) => category.id === categoryId);
  const cover = images[0];

  return (
    <>
      {serverError && (
        <div ref={errorRef}>
          <ErrorAlert message={serverError} />
        </div>
      )}

      <form
        onSubmit={(e) => e.preventDefault()}
        className="flex flex-col gap-8 md:flex-row md:flex-wrap md:items-start"
      >
        <section className="flex flex-col gap-3 md:max-w-[420px] md:flex-[1_1_320px]">
          {images.length === 0 && (
            <div className="flex aspect-[4/5] max-h-80 items-center justify-center overflow-hidden rounded-2xl border bg-[#FFF3C4] md:max-h-none">
              <span className="px-6 text-center text-sm text-muted-foreground">
                전단 사진을 올리면 여기에 보여요
              </span>
            </div>
          )}
          <LeafletImagePicker
            images={images}
            onChange={setImages}
            onProcessingChange={setResizing}
            disabled={submitting || isSubmitting}
          />
          <FieldError message={imageError ?? undefined} />
        </section>

        <section className="flex min-w-0 flex-col gap-5 md:flex-[2_1_480px]">
          <div className="flex flex-col gap-5 md:rounded-[18px] md:border md:p-6">
            <div className="flex flex-col gap-2">
              <span className="text-sm font-bold">업종</span>
              <Controller
                control={control}
                name="categoryId"
                render={({ field }) => (
                  <div className="flex flex-wrap gap-2">
                    {categories.map((category) => (
                      <Chip
                        key={category.id}
                        active={field.value === category.id}
                        onClick={() => field.onChange(category.id)}
                      >
                        {category.name}
                      </Chip>
                    ))}
                  </div>
                )}
              />
              <FieldError message={errors.categoryId?.message} />
            </div>

            <div className="flex flex-col gap-4 md:flex-row md:flex-wrap">
              <label className="flex flex-col gap-2 md:flex-[1_1_260px]">
                <span className="text-sm font-bold">혜택 제목</span>
                <input
                  {...register("title")}
                  maxLength={40}
                  placeholder="예: 필라테스 무료 체험 1회"
                  aria-invalid={Boolean(errors.title)}
                  className={inputClass}
                />
                <FieldError message={errors.title?.message} />
              </label>
              <label className="flex flex-col gap-2 md:flex-[1_1_260px]">
                <span className="text-sm font-bold">
                  카드에 크게 보일 한 줄{" "}
                  <span className="font-normal text-muted-foreground">(20자)</span>
                </span>
                <input
                  {...register("summary")}
                  maxLength={20}
                  placeholder="예: 체험 무료"
                  aria-invalid={Boolean(errors.summary)}
                  className={inputClass}
                />
                <FieldError message={errors.summary?.message} />
              </label>
            </div>

            <label className="flex flex-col gap-2">
              <span className="text-sm font-bold">
                혜택 내용 <span className="font-normal text-muted-foreground">(선택)</span>
              </span>
              <Textarea
                {...register("description")}
                maxLength={1000}
                placeholder="예: 첫 방문 고객 1회 무료, 예약 필수"
                className="min-h-[50px] rounded-xl px-3.5 py-3 text-base md:text-base"
              />
              <FieldError message={errors.description?.message} />
            </label>

            <div className="flex flex-col gap-2">
              <span className="text-sm font-bold">혜택 기간</span>
              <div className="flex items-end gap-2.5">
                <label className="flex flex-1 flex-col gap-1">
                  <span className="text-xs text-muted-foreground">시작</span>
                  <input
                    type="date"
                    {...register("startDate")}
                    className={cn(inputClass, "h-12 px-3")}
                  />
                </label>
                <span className="pb-3.5 text-muted-foreground">~</span>
                <label className="flex flex-1 flex-col gap-1">
                  <span className="text-xs font-bold text-brand-strong">끝 · 필수</span>
                  <input
                    type="date"
                    {...register("endDate")}
                    min={todayString()}
                    aria-invalid={Boolean(errors.endDate)}
                    className={cn(inputClass, "h-12 border-[1.5px] border-point bg-[#FFF8F0] px-3")}
                  />
                </label>
              </div>
              <FieldError message={errors.startDate?.message} />
              {errors.endDate ? (
                <FieldError message={errors.endDate.message} />
              ) : (
                <span className="text-[13px] text-brand-strong">
                  끝나는 날짜를 꼭 넣어 주세요. 날짜가 없으면 반려될 수 있어요.
                </span>
              )}
            </div>

            <Controller
              control={control}
              name="regionCodes"
              render={({ field }) => (
                <RegionPicker
                  regions={regions}
                  storeRegionCode={store?.regionCode ?? null}
                  value={field.value}
                  onChange={field.onChange}
                />
              )}
            />
            <FieldError message={errors.regionCodes?.message} />

            <label className="flex flex-col gap-2">
              <span className="text-sm font-bold">
                가게 링크 <span className="font-normal text-muted-foreground">(선택)</span>
              </span>
              <input
                {...register("linkUrl")}
                type="url"
                maxLength={200}
                placeholder="예약·홈페이지 주소"
                aria-invalid={Boolean(errors.linkUrl)}
                className={inputClass}
              />
              <FieldError message={errors.linkUrl?.message} />
            </label>
          </div>

          <div className="flex flex-col gap-5 md:flex-row md:flex-wrap md:items-center md:justify-between">
            <div className="flex items-center gap-3 rounded-[14px] border px-3.5 py-3">
              {cover ? (
                <img
                  src={imageSrc(cover)}
                  alt="대표 사진"
                  className="size-[52px] shrink-0 rounded-[10px] bg-[#FFF3C4] object-cover"
                />
              ) : (
                <LeafletThumb
                  categoryCode={categoryOf?.code ?? ""}
                  summary={summary || "혜택 한 줄"}
                  className="size-[52px] rounded-[10px] p-1.5 text-xs"
                />
              )}
              <div className="flex min-w-0 flex-col gap-0.5">
                <span className="text-xs text-muted-foreground">이웃에게 이렇게 보여요</span>
                <span className="truncate text-[15px] font-bold">{title || "혜택 제목"}</span>
                <span className="flex gap-x-2 text-[13px] text-secondary-foreground">
                  <span>{store?.name}</span>
                  {categoryOf && <span>{categoryOf.name}</span>}
                </span>
              </div>
            </div>
            <div className="flex flex-col gap-2 md:flex-row md:gap-2.5">
              <Button
                type="button"
                variant="outline"
                size="lg"
                disabled={busy}
                onClick={submit(false)}
                className="h-14 rounded-2xl text-[17px] md:h-12 md:rounded-xl md:px-6 md:text-base"
              >
                임시 저장
              </Button>
              <Button
                type="button"
                size="lg"
                disabled={busy}
                onClick={submit(true)}
                className="bg-brand text-foreground hover:bg-brand/85 h-14 rounded-2xl text-[17px] font-bold md:h-12 md:rounded-xl md:px-6 md:text-base"
              >
                심사 요청하기
              </Button>
            </div>
          </div>
          <span className="text-center text-[13px] text-muted-foreground md:text-right">
            승인되면 알림으로 알려드려요. 등록은 무료예요.
          </span>
        </section>
      </form>
    </>
  );
}
