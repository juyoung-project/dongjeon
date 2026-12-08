import type { OwnerWeeklyStats } from "@/features/owner/types";
import { cn } from "@/lib/utils";

function diffLabel(current: number, previous: number) {
  const diff = current - previous;
  if (diff === 0) return { text: "지난주와 같아요", up: false };
  return { text: `지난주보다 ${diff > 0 ? "+" : ""}${diff}`, up: diff > 0 };
}

function Stat({ label, value, previous }: { label: string; value: number; previous: number }) {
  const diff = diffLabel(value, previous);
  return (
    <div className="flex flex-col gap-0.5 rounded-[14px] bg-brand-tint p-3 md:bg-transparent md:p-0">
      <span className="text-xs text-secondary-foreground md:text-[13px] md:text-muted-foreground">
        {label}
      </span>
      <span className="text-xl font-bold md:text-[26px]">{value.toLocaleString()}</span>
      <span
        className={cn(
          "hidden text-[13px] md:inline",
          diff.up ? "text-success" : "text-muted-foreground",
        )}
      >
        {diff.text}
      </span>
    </div>
  );
}

// 최근 7일 성과. 막대는 한 계열이라 범례 없이 제목이 이름을 대신하고, 가장 높은 날만 숫자와 진한 색으로 짚는다.
export function WeeklyStats({ stats }: { stats: OwnerWeeklyStats }) {
  const max = Math.max(1, ...stats.daily.map((day) => day.views));

  return (
    <section className="flex flex-col gap-4 md:rounded-[18px] md:border md:p-7">
      <div className="grid grid-cols-3 gap-2 md:gap-3">
        <Stat label="조회" value={stats.views} previous={stats.previousViews} />
        <Stat label="저장" value={stats.saves} previous={stats.previousSaves} />
        <Stat label="전화 · 길찾기" value={stats.contacts} previous={stats.previousContacts} />
      </div>
      <figure className="hidden flex-col gap-2 md:flex">
        <figcaption className="text-[13px] text-muted-foreground">요일별 조회</figcaption>
        <div className="grid h-[120px] grid-cols-7 items-end gap-2.5" aria-hidden>
          {stats.daily.map((day) => {
            const top = day.views === max;
            return (
              <div
                key={day.label}
                title={`${day.label}요일 조회 ${day.views}`}
                className="flex h-full flex-col items-center justify-end gap-1.5"
              >
                {top && <span className="text-xs text-secondary-foreground">{day.views}</span>}
                <div
                  className={cn("w-full max-w-10 rounded-t", top ? "bg-point" : "bg-brand")}
                  style={{ height: `${Math.max(4, Math.round((day.views / max) * 80))}px` }}
                />
                <span className="text-xs text-muted-foreground">{day.label}</span>
              </div>
            );
          })}
        </div>
        <table className="sr-only">
          <caption>요일별 조회</caption>
          <tbody>
            {stats.daily.map((day) => (
              <tr key={day.label}>
                <th scope="row">{day.label}</th>
                <td>{day.views}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </figure>
    </section>
  );
}
