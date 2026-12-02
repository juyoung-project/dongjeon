import type { ReactNode } from "react";

interface SettingRowProps {
  title: string;
  description: ReactNode;
  action: ReactNode;
}

// 상세 창 아래쪽의 설정 줄(생산 구성, 거래처 단가 등). DangerZone 과 같은 모양이지만 되돌릴 수 있는 동작에 쓴다.
export function SettingRow({ title, description, action }: SettingRowProps) {
  return (
    <section className="flex flex-wrap items-center justify-between gap-3 border-t pt-5">
      <div className="min-w-0 flex-1 space-y-0.5">
        <h3 className="text-sm font-semibold">{title}</h3>
        <p className="text-xs text-muted-foreground">{description}</p>
      </div>
      <div className="shrink-0">{action}</div>
    </section>
  );
}
