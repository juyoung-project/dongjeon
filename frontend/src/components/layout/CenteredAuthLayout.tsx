import type { ReactNode } from "react";
import { BRAND_DESCRIPTOR, BRAND_NAME } from "@/lib/brand";

interface CenteredAuthLayoutProps {
  children: ReactNode;
}

export function CenteredAuthLayout({ children }: CenteredAuthLayoutProps) {
  return (
    <div className="flex min-h-svh w-full items-center justify-center bg-background p-6 pt-[max(1.5rem,env(safe-area-inset-top))]">
      <div className="w-full max-w-sm">
        <div className="mb-10 flex items-center gap-2">
          <span className="text-xl font-bold">{BRAND_NAME}</span>
          <span className="text-sm text-muted-foreground">{BRAND_DESCRIPTOR}</span>
        </div>
        {children}
      </div>
    </div>
  );
}
