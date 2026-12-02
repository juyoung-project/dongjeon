// 브라우저 현지 날짜 기준 yyyy-MM-dd. toISOString 은 UTC 라 한국 시간 오전 9시 이전에 하루 전 날짜가 된다.
export function toDateString(date: Date): string {
  const offset = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - offset).toISOString().slice(0, 10);
}

export function todayString(): string {
  return toDateString(new Date());
}

export function daysAgoString(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() - days);
  return toDateString(date);
}

// 서버의 LocalDateTime 문자열(yyyy-MM-ddTHH:mm:ss...)을 "MM-dd HH:mm" 으로 줄인다.
export function shortDateTime(value: string): string {
  return value.slice(5, 16).replace("T", " ");
}

// 서버의 YearMonth 문자열(yyyy-MM)
export function currentMonthString(): string {
  return todayString().slice(0, 7);
}

export function addMonths(month: string, amount: number): string {
  const [year, mon] = month.split("-").map(Number);
  const index = year * 12 + (mon - 1) + amount;
  return `${Math.floor(index / 12)}-${String((index % 12) + 1).padStart(2, "0")}`;
}

export function formatMonth(month: string): string {
  const [year, mon] = month.split("-").map(Number);
  return `${year}년 ${mon}월`;
}

const DAY_FORMAT = new Intl.DateTimeFormat("ko-KR", {
  month: "long",
  day: "numeric",
  weekday: "short",
});
const DAY_WITH_YEAR_FORMAT = new Intl.DateTimeFormat("ko-KR", {
  year: "numeric",
  month: "long",
  day: "numeric",
  weekday: "short",
});

// 날짜별로 묶은 목록의 머리글. yyyy-MM-dd(또는 그로 시작하는 일시)를 받는다.
export function dayLabel(value: string): string {
  const date = value.slice(0, 10);
  if (date === todayString()) return "오늘";
  if (date === daysAgoString(1)) return "어제";
  const [year, month, day] = date.split("-").map(Number);
  const format = year === new Date().getFullYear() ? DAY_FORMAT : DAY_WITH_YEAR_FORMAT;
  return format.format(new Date(year, month - 1, day));
}

// 날짜순으로 정렬된 목록을 순서를 유지한 채 같은 날짜끼리 묶는다.
export function groupByDay<T>(rows: T[], dateOf: (row: T) => string): [string, T[]][] {
  const groups: [string, T[]][] = [];
  for (const row of rows) {
    const date = dateOf(row).slice(0, 10);
    const lastGroup = groups.at(-1);
    if (lastGroup && lastGroup[0] === date) lastGroup[1].push(row);
    else groups.push([date, [row]]);
  }
  return groups;
}
