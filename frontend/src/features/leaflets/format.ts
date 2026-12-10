import { todayString } from "@/lib/date";

const DAY_MS = 24 * 60 * 60 * 1000;
// 도보 1분에 걷는 거리(m), 약 4km/h
const WALK_METERS_PER_MINUTE = 67;

function dayNumber(date: string): number {
  const [year, month, day] = date.slice(0, 10).split("-").map(Number);
  return Date.UTC(year, month - 1, day) / DAY_MS;
}

// 오늘부터 끝나는 날까지 남은 날 수. 오늘 끝나면 0.
export function daysLeft(endAt: string): number {
  return dayNumber(endAt) - dayNumber(todayString());
}

// 마감 임박 강조 기준(기획서 7.1: 3일 이하 강조)
export function isDueSoon(endAt: string): boolean {
  return daysLeft(endAt) <= 3;
}

export function dueLabel(endAt: string): string {
  const days = daysLeft(endAt);
  if (days < 0) return "마감";
  if (days === 0) return "오늘 마감";
  if (days === 1) return "내일 마감";
  return `${days}일 남음`;
}

// "12/4" 처럼 월/일만 쓴다.
export function monthDay(value: string): string {
  const [, month, day] = value.slice(0, 10).split("-").map(Number);
  return `${month}/${day}`;
}

export function periodLabel(startAt: string, endAt: string): string {
  return `${monthDay(startAt)} ~ ${monthDay(endAt)}`;
}

export function distanceLabel(meters: number): string {
  return meters >= 1000 ? `${(meters / 1000).toFixed(1)}km` : `${meters}m`;
}

export function walkLabel(meters: number): string {
  return `걸어서 ${Math.max(1, Math.round(meters / WALK_METERS_PER_MINUTE))}분`;
}

// 시작한 날부터 오늘까지 지난 날 수. 오늘 시작하면 0.
export function daysSince(startAt: string): number {
  return dayNumber(todayString()) - dayNumber(startAt);
}
