import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { BrandLogo } from "@/components/brand/BrandLogo";
import { BRAND_DESCRIPTOR } from "@/lib/brand";
import { ROUTES } from "@/lib/constants";

interface CenteredAuthLayoutProps {
  children: ReactNode;
}

export function CenteredAuthLayout({ children }: CenteredAuthLayoutProps) {
  return (
    <div className="flex min-h-svh w-full items-center justify-center bg-background p-6 pt-[max(1.5rem,env(safe-area-inset-top))]">
      <div className="w-full max-w-sm">
        <div className="mb-10 flex items-center gap-2">
          <Link to={ROUTES.home} aria-label="홈으로">
            <BrandLogo />
          </Link>
          <span className="text-sm text-muted-foreground">{BRAND_DESCRIPTOR}</span>
        </div>
        {children}
      </div>
    </div>
  );
}
