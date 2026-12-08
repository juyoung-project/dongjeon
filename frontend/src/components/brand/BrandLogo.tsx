import { BRAND_NAME } from "@/lib/brand";
import { cn } from "@/lib/utils";

interface BrandLogoProps {
  className?: string;
  // 좁은 곳에서는 심볼만 보인다.
  symbolOnly?: boolean;
}

// 기획서 10. 브랜드의 로고 설명(좌우로 엇갈려 쌓인 막대 3개, 아래 장일수록 연하게)을 따른 임시 심볼.
// 확정 로고 파일이 정해지면 이 컴포넌트만 바꾼다.
export function BrandLogo({ className, symbolOnly = false }: BrandLogoProps) {
  return (
    <span className={cn("inline-flex items-center gap-2", className)}>
      <svg viewBox="0 0 32 32" className="size-8 shrink-0" aria-hidden>
        <rect x="4" y="21" width="22" height="6" rx="2" fill="#FFC83D" />
        <rect x="7" y="13" width="22" height="6" rx="2" fill="#FF9A3D" />
        <rect x="3" y="5" width="22" height="6" rx="2" fill="#F06A0F" />
      </svg>
      {symbolOnly ? (
        <span className="sr-only">{BRAND_NAME}</span>
      ) : (
        <span className="text-xl font-bold tracking-tight">{BRAND_NAME}</span>
      )}
    </span>
  );
}
