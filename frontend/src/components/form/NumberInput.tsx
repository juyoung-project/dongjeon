import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";

interface NumberInputProps {
  id?: string;
  value: unknown;
  onChange: (value: number | undefined) => void;
  onBlur?: () => void;
  // 금액처럼 큰 수는 세 자리마다 쉼표를 넣어 보여준다.
  thousands?: boolean;
  suffix?: string;
  placeholder?: string;
  className?: string;
  "aria-invalid"?: boolean;
}

// 0 이상의 정수만 받는다. 빈 칸은 0 이 아니라 '입력 안 함'(undefined)이다.
export function NumberInput({
  id,
  value,
  onChange,
  onBlur,
  thousands = false,
  suffix,
  placeholder,
  className,
  ...rest
}: NumberInputProps) {
  const numeric = typeof value === "number" && Number.isFinite(value) ? value : undefined;
  const text = numeric == null ? "" : thousands ? numeric.toLocaleString("ko-KR") : String(numeric);

  return (
    <div className="relative">
      <Input
        id={id}
        type="text"
        inputMode="numeric"
        autoComplete="off"
        value={text}
        placeholder={placeholder}
        onBlur={onBlur}
        onChange={(e) => {
          const digits = e.target.value.replace(/[^0-9]/g, "");
          onChange(digits === "" ? undefined : Number(digits));
        }}
        className={cn("text-right tabular-nums", suffix && "pr-9", className)}
        {...rest}
      />
      {suffix && (
        <span className="pointer-events-none absolute top-1/2 right-3 -translate-y-1/2 text-sm text-muted-foreground">
          {suffix}
        </span>
      )}
    </div>
  );
}
