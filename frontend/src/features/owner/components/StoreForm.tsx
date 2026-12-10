import { useState, type ChangeEvent } from "react";
import { useForm, type UseFormRegisterReturn } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { FormField } from "@/components/form/FormField";
import { isApiError } from "@/api/errors";
import { useKakaoPostcode } from "@/features/owner/hooks/useKakaoPostcode";
import type { StoreCreateRequest, StoreDetail } from "@/features/owner/types";

const ADDRESS_REQUIRED = "주소 검색으로 주소를 선택해주세요.";
const ADDRESS_TOO_LONG = "주소가 너무 깁니다. 다른 주소를 선택해주세요.";

// 서버 검증(StoreCreateRequest, StoreUpdateRequest)과 같은 규칙이다.
const schema = z.object({
  name: z
    .string()
    .trim()
    .min(1, "가게 이름을 입력해주세요.")
    .max(100, "가게 이름은 100자 이하여야 합니다."),
  businessNo: z.string().regex(/^\d{10}$/, "사업자등록번호는 숫자 10자리여야 합니다."),
  ceoName: z
    .string()
    .trim()
    .min(1, "대표자명을 입력해주세요.")
    .max(10, "대표자명은 10자 이하여야 합니다."),
  phone: z
    .string()
    .min(1, "연락처를 입력해주세요.")
    .regex(/^\d{1,12}$/, "연락처는 숫자만 12자리까지 입력할 수 있습니다."),
  businessHours: z.string().trim().max(100, "영업시간은 100자 이하여야 합니다."),
  zipCode: z.string().regex(/^\d{5}$/, ADDRESS_REQUIRED),
  roadAddress: z.string().min(1, ADDRESS_REQUIRED).max(80, ADDRESS_TOO_LONG),
  jibunAddress: z.string().max(80, ADDRESS_TOO_LONG),
  addressDetail: z.string().trim().max(40, "상세 주소는 40자 이하여야 합니다."),
});

type FormValues = z.infer<typeof schema>;

// 서버 오류 중 칸 아래에 보일 것
const BUSINESS_NO_DUPLICATE_CODE = "B409";
// 동시에 같은 사업자등록번호를 등록하면 DB 유일 제약 오류(D409)로 오는데, 그 메시지는 일반 문구라 고정 문구를 보인다.
const DATA_CONFLICT_CODE = "D409";
const BUSINESS_NO_DUPLICATE_MESSAGE = "이미 등록된 사업자등록번호입니다.";
const ADDRESS_ERROR_CODE = "AD400";

interface StoreFormProps {
  // edit 에서는 사업자등록번호·대표자명을 읽기 전용으로 보인다.
  mode: "create" | "edit";
  defaultValues?: StoreDetail;
  // 실패하면 거부된 Promise 를 돌려준다. 오류 표시는 이 폼이 한다.
  onSubmit: (values: StoreCreateRequest) => Promise<void>;
}

function toFormValues(store?: StoreDetail): FormValues {
  return {
    name: store?.name ?? "",
    businessNo: store?.businessNo ?? "",
    ceoName: store?.ceoName ?? "",
    phone: store?.phone ?? "",
    businessHours: store?.businessHours ?? "",
    zipCode: store?.zipCode ?? "",
    roadAddress: store?.roadAddress ?? "",
    jibunAddress: store?.jibunAddress ?? "",
    addressDetail: store?.addressDetail ?? "",
  };
}

function toRequest(values: FormValues): StoreCreateRequest {
  return {
    ...values,
    businessHours: values.businessHours || null,
    jibunAddress: values.jibunAddress || null,
    addressDetail: values.addressDetail || null,
  };
}

// 하이픈·공백을 섞어 입력해도 숫자만 남긴다.
function digitsOnly(field: UseFormRegisterReturn) {
  return {
    ...field,
    inputMode: "numeric" as const,
    onChange: (e: ChangeEvent<HTMLInputElement>) => {
      e.target.value = e.target.value.replace(/\D/g, "");
      return field.onChange(e);
    },
  };
}

export function StoreForm({ mode, defaultValues, onSubmit }: StoreFormProps) {
  const { open: openPostcode } = useKakaoPostcode();
  const [serverError, setServerError] = useState<string | null>(null);
  const [businessNoError, setBusinessNoError] = useState<string | null>(null);
  const [addressError, setAddressError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: toFormValues(defaultValues),
  });

  const searchAddress = () => {
    setAddressError(null);
    openPostcode((address) => {
      const options = { shouldDirty: true, shouldValidate: true };
      setValue("zipCode", address.zipCode, options);
      setValue("roadAddress", address.roadAddress, options);
      setValue("jibunAddress", address.jibunAddress, options);
    }).catch(() => setAddressError("주소 검색을 열지 못했습니다. 잠시 후 다시 시도해주세요."));
  };

  const submit = async (values: FormValues) => {
    setServerError(null);
    setBusinessNoError(null);
    setAddressError(null);
    try {
      await onSubmit(toRequest(values));
    } catch (e) {
      if (!isApiError(e)) {
        setServerError("저장하지 못했습니다. 잠시 후 다시 시도해주세요.");
      } else if (mode === "create" && e.code === BUSINESS_NO_DUPLICATE_CODE) {
        setBusinessNoError(e.message);
      } else if (mode === "create" && e.code === DATA_CONFLICT_CODE) {
        setBusinessNoError(BUSINESS_NO_DUPLICATE_MESSAGE);
      } else if (e.code === ADDRESS_ERROR_CODE) {
        setAddressError(e.message);
      } else {
        setServerError(e.message);
      }
    }
  };

  const addressFieldError =
    errors.zipCode?.message ??
    errors.roadAddress?.message ??
    errors.jibunAddress?.message ??
    addressError ??
    undefined;

  return (
    <form onSubmit={handleSubmit(submit)} className="space-y-5">
      {serverError && <ErrorAlert message={serverError} />}

      <FormField id="store-name" label="가게 이름" required error={errors.name?.message}>
        <Input id="store-name" autoComplete="organization" {...register("name")} />
      </FormField>

      {mode === "create" ? (
        <>
          <FormField
            id="store-business-no"
            label="사업자등록번호"
            required
            hint="숫자 10자리"
            error={errors.businessNo?.message ?? businessNoError ?? undefined}
          >
            <Input id="store-business-no" {...digitsOnly(register("businessNo"))} />
          </FormField>
          <FormField id="store-ceo-name" label="대표자명" required error={errors.ceoName?.message}>
            <Input id="store-ceo-name" autoComplete="name" {...register("ceoName")} />
          </FormField>
        </>
      ) : (
        <>
          <FormField
            id="store-business-no"
            label="사업자등록번호"
            hint="사업자등록번호와 대표자명은 바꿀 수 없습니다."
          >
            <Input id="store-business-no" value={defaultValues?.businessNo ?? ""} readOnly />
          </FormField>
          <FormField id="store-ceo-name" label="대표자명">
            <Input id="store-ceo-name" value={defaultValues?.ceoName ?? ""} readOnly />
          </FormField>
        </>
      )}

      <FormField
        id="store-phone"
        label="연락처"
        required
        hint="숫자만 입력해주세요."
        error={errors.phone?.message}
      >
        <Input id="store-phone" type="tel" autoComplete="tel" {...digitsOnly(register("phone"))} />
      </FormField>

      <FormField
        id="store-business-hours"
        label="영업시간"
        hint="예: 평일 10:00~20:00, 일요일 휴무"
        error={errors.businessHours?.message}
      >
        <Input id="store-business-hours" {...register("businessHours")} />
      </FormField>

      <FormField id="store-road-address" label="주소" required error={addressFieldError}>
        <div className="flex gap-2">
          <Input
            aria-label="우편번호"
            placeholder="우편번호"
            readOnly
            className="w-28 shrink-0"
            {...register("zipCode")}
          />
          <Button type="button" variant="outline" onClick={searchAddress}>
            <Search aria-hidden />
            주소 검색
          </Button>
        </div>
        <Input
          id="store-road-address"
          placeholder="도로명 주소"
          readOnly
          {...register("roadAddress")}
        />
        <Input
          aria-label="지번 주소"
          placeholder="지번 주소"
          readOnly
          {...register("jibunAddress")}
        />
      </FormField>

      <FormField
        id="store-address-detail"
        label="상세 주소"
        hint="동·호수, 층 등"
        error={errors.addressDetail?.message}
      >
        <Input id="store-address-detail" {...register("addressDetail")} />
      </FormField>

      <Button
        type="submit"
        disabled={isSubmitting}
        className="bg-brand text-foreground hover:bg-brand/85 w-full"
      >
        {isSubmitting ? "저장 중..." : mode === "create" ? "가게 등록하기" : "저장하기"}
      </Button>
    </form>
  );
}
