import { useEffect, useMemo, useState, type DragEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Controller, useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Check, ChevronLeft, ImagePlus } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { getCategories } from "@/features/leaflets/api";
import type { Category } from "@/features/leaflets/types";
import { LeafletThumb } from "@/features/leaflets/components/LeafletThumb";
import { createLeaflet, getMyStoreOrNull } from "@/features/owner/api";
import type { StoreDetail } from "@/features/owner/types";
import { todayString } from "@/lib/date";
import { ROUTES } from "@/lib/constants";
import { cn } from "@/lib/utils";

// 노출 반경(leaflets.radius_m). 기본 2000m, 최대값은 서버가 제한한다.
const RADIUS_OPTIONS = [
  { value: 500, label: "500m" },
  { value: 1000, label: "1km" },
  { value: 2000, label: "2km" },
  { value: 3000, label: "3km" },
];
const DEFAULT_RADIUS = 2000;

// leaflet_attachments.file_ext 에 맞춘 형식
const IMAGE_ACCEPT = "image/jpeg,image/png,image/webp";

// 길이 제한은 leaflets 컬럼 길이와 같다.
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
    linkUrl: z.union([
      z.literal(""),
      z.url({ error: "http:// 또는 https:// 로 시작하는 주소를 적어 주세요." }).max(200),
    ]),
    startDate: z.string().min(1, "시작 날짜를 골라 주세요."),
    endDate: z.string().min(1, "끝나는 날짜를 꼭 넣어 주세요."),
    radiusM: z.number(),
  })
  .refine((v) => !v.startDate || !v.endDate || v.startDate <= v.endDate, {
    message: "끝나는 날짜는 시작 날짜와 같거나 뒤여야 해요.",
    path: ["endDate"],
  })
  .refine((v) => !v.endDate || v.endDate >= todayString(), {
    message: "끝나는 날짜가 이미 지났어요.",
    path: ["endDate"],
  });

type FormValues = z.infer<typeof schema>;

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

export function LeafletUploadPage() {
  const navigate = useNavigate();
  const [categories, setCategories] = useState<Category[]>([]);
  const [store, setStore] = useState<StoreDetail | null>(null);
  const [image, setImage] = useState<File | null>(null);
  const [imageError, setImageError] = useState<string | null>(null);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      title: "",
      summary: "",
      description: "",
      linkUrl: "",
      startDate: todayString(),
      endDate: "",
      radiusM: DEFAULT_RADIUS,
    },
  });

  useEffect(() => {
    Promise.all([getCategories(), getMyStoreOrNull()])
      .then(([categoryResult, storeResult]) => {
        setCategories(categoryResult);
        setStore(storeResult);
      })
      .catch(() => setServerError("업종을 불러오지 못했어요. 잠시 뒤 다시 열어 주세요."));
  }, []);

  // 미리보기 주소는 사진을 바꾸거나 화면을 나갈 때 풀어 준다.
  const imageUrl = useMemo(() => (image ? URL.createObjectURL(image) : null), [image]);
  useEffect(
    () => () => {
      if (imageUrl) URL.revokeObjectURL(imageUrl);
    },
    [imageUrl],
  );

  const pickImage = (file: File | undefined) => {
    if (!file) return;
    if (!IMAGE_ACCEPT.split(",").includes(file.type)) {
      setImageError("JPG, PNG, WEBP 사진만 올릴 수 있어요.");
      return;
    }
    setImageError(null);
    setImage(file);
  };

  const onDrop = (e: DragEvent<HTMLLabelElement>) => {
    e.preventDefault();
    pickImage(e.dataTransfer.files[0]);
  };

  const submit = (requestReview: boolean) =>
    handleSubmit(async (values) => {
      if (requestReview && !image) {
        setImageError("심사를 받으려면 전단 사진을 올려 주세요.");
        return;
      }
      setServerError(null);
      try {
        await createLeaflet({
          categoryId: values.categoryId,
          title: values.title,
          summary: values.summary,
          description: values.description || null,
          linkUrl: values.linkUrl || null,
          startAt: `${values.startDate}T00:00:00`,
          endAt: `${values.endDate}T23:59:59`,
          radiusM: values.radiusM,
          image,
          requestReview,
        });
        toast(requestReview ? "심사를 요청했어요. 승인되면 알려드려요." : "임시 저장했어요.");
        navigate(ROUTES.owner);
      } catch {
        setServerError("저장하지 못했어요. 잠시 뒤 다시 시도해 주세요.");
      }
    });

  const [title, summary, categoryId] = useWatch({
    control,
    name: ["title", "summary", "categoryId"],
  });
  const categoryOf = categories.find((category) => category.id === categoryId);

  const steps = [
    { label: "사진 올리기", done: image !== null },
    { label: "내용 입력", done: false },
    { label: "심사 요청", done: false },
  ];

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
          <ol className="ml-auto hidden items-center gap-2 text-sm md:flex">
            {steps.map((step, index) => (
              <li key={step.label} className="flex items-center gap-2">
                {index > 0 && <span className="h-px w-6 bg-input" aria-hidden />}
                <span
                  className={cn(
                    "flex size-[22px] items-center justify-center rounded-full text-xs font-bold",
                    step.done
                      ? "bg-success-soft text-success"
                      : index === 1
                        ? "bg-brand"
                        : "bg-muted",
                  )}
                >
                  {step.done ? <Check className="size-3.5" aria-hidden /> : index + 1}
                </span>
                <span className={index === 1 ? "font-bold" : "text-muted-foreground"}>
                  {step.label}
                </span>
              </li>
            ))}
          </ol>
        </div>
      </header>

      <main className="mx-auto flex max-w-[1200px] flex-col gap-5 px-5 pt-5 pb-10 md:px-8 md:pt-12 md:pb-26">
        <div className="flex flex-col gap-1">
          <h1 className="text-lg font-bold md:text-[28px]">전단 내용을 적어 주세요</h1>
          <span className="text-sm text-muted-foreground md:text-[15px]">
            이웃이 보기 쉽게 핵심만 짧게 적으면 돼요. 주황색 칸은 꼭 채워 주세요.
          </span>
        </div>

        {serverError && <ErrorAlert message={serverError} />}

        <form
          onSubmit={(e) => e.preventDefault()}
          className="flex flex-col gap-8 md:flex-row md:flex-wrap md:items-start"
        >
          <section className="flex flex-col gap-3 md:max-w-[420px] md:flex-[1_1_320px]">
            <div className="flex aspect-[4/5] max-h-80 items-center justify-center overflow-hidden rounded-2xl border bg-[#FFF3C4] md:max-h-none">
              {imageUrl ? (
                <img src={imageUrl} alt="올린 전단 사진" className="size-full object-contain" />
              ) : (
                <span className="px-6 text-center text-sm text-muted-foreground">
                  전단 사진을 올리면 여기에 보여요
                </span>
              )}
            </div>
            <label
              onDragOver={(e) => e.preventDefault()}
              onDrop={onDrop}
              className="relative flex min-h-16 cursor-pointer items-center justify-center gap-2 rounded-[14px] border-[1.5px] border-dashed border-input text-sm text-secondary-foreground"
            >
              <ImagePlus className="size-5" aria-hidden />
              {image ? "다른 사진으로 바꾸기" : "전단 사진 올리기"}
              <span className="hidden md:inline">(끌어다 놓아도 돼요)</span>
              <input
                type="file"
                accept={IMAGE_ACCEPT}
                onChange={(e) => pickImage(e.target.files?.[0])}
                className="sr-only"
              />
            </label>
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
                      className={cn(
                        inputClass,
                        "h-12 border-[1.5px] border-point bg-[#FFF8F0] px-3",
                      )}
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

              <div className="flex flex-col gap-2">
                <div className="flex items-baseline justify-between">
                  <span className="text-sm font-bold">보여줄 거리</span>
                  <span className="text-[13px] text-muted-foreground">
                    가게에서 이 거리 안의 이웃에게 보여요
                  </span>
                </div>
                <Controller
                  control={control}
                  name="radiusM"
                  render={({ field }) => (
                    <div className="flex flex-wrap gap-2">
                      {RADIUS_OPTIONS.map((option) => (
                        <Chip
                          key={option.value}
                          active={field.value === option.value}
                          onClick={() => field.onChange(option.value)}
                        >
                          {option.label}
                        </Chip>
                      ))}
                    </div>
                  )}
                />
              </div>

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
                <LeafletThumb
                  categoryCode={categoryOf?.code ?? ""}
                  summary={summary || "혜택 한 줄"}
                  className="size-[52px] rounded-[10px] p-1.5 text-xs"
                />
                <div className="flex min-w-0 flex-col gap-0.5">
                  <span className="text-xs text-muted-foreground">이웃에게 이렇게 보여요</span>
                  <span className="truncate text-[15px] font-bold">{title || "혜택 제목"}</span>
                  <span className="text-[13px] text-secondary-foreground">
                    {store?.name}
                    {categoryOf && ` · ${categoryOf.name}`}
                  </span>
                </div>
              </div>
              <div className="flex flex-col gap-2 md:flex-row md:gap-2.5">
                <Button
                  type="button"
                  variant="outline"
                  size="lg"
                  disabled={isSubmitting}
                  onClick={submit(false)}
                  className="h-[52px] rounded-[14px] text-base"
                >
                  임시 저장
                </Button>
                <Button
                  type="button"
                  size="lg"
                  disabled={isSubmitting}
                  onClick={submit(true)}
                  className="h-14 rounded-2xl bg-brand text-[17px] font-bold text-foreground hover:bg-brand/80 md:h-[52px] md:rounded-[14px] md:px-6 md:text-base"
                >
                  심사 요청하기
                </Button>
              </div>
            </div>
            <span className="text-center text-[13px] text-muted-foreground md:text-right">
              승인되면 알림으로 알려드려요 · 등록은 무료예요
            </span>
          </section>
        </form>
      </main>
    </div>
  );
}
