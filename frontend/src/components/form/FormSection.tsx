import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

interface FormSectionProps {
  title?: string;
  description?: ReactNode;
  className?: string;
  children: ReactNode;
}

// 휴대폰은 한 줄에 한 칸, 넓은 화면은 두 칸까지. 넓게 써야 하는 칸은 sm:col-span-2 를 준다.
export function FormSection({ title, description, className, children }: FormSectionProps) {
  return (
    <section className={cn("space-y-3", className)}>
      {(title || description) && (
        <div className="space-y-0.5">
          {title && <h3 className="text-sm font-semibold">{title}</h3>}
          {description && <p className="text-xs text-muted-foreground">{description}</p>}
        </div>
      )}
      <div className="grid gap-4 sm:grid-cols-2">{children}</div>
    </section>
  );
}
