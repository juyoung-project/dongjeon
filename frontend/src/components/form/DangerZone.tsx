import type { ReactNode } from "react";

interface DangerZoneProps {
  title: string;
  description: ReactNode;
  action: ReactNode;
}

// 저장 버튼과 떨어진 곳에 두어 잘못 누르지 않게 한다.
export function DangerZone({ title, description, action }: DangerZoneProps) {
  return (
    <section className="flex flex-wrap items-center justify-between gap-3 border-t pt-5">
      <div className="min-w-0 space-y-0.5">
        <h3 className="text-sm font-semibold">{title}</h3>
        <p className="text-xs text-muted-foreground">{description}</p>
      </div>
      {action}
    </section>
  );
}
