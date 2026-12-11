import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { AdminLayout } from "@/components/layout/AdminLayout";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { getDashboard } from "@/features/admin/api";
import type { AdminDashboard } from "@/features/admin/types";
import { regionLabel } from "@/features/region/regions";
import { ROUTES } from "@/lib/constants";

interface StatProps {
  label: string;
  value: string;
  to?: string;
}

function Stat({ label, value, to }: StatProps) {
  const body = (
    <>
      <span className="text-sm text-muted-foreground">{label}</span>
      <span className="text-[26px] font-bold tracking-[-0.02em]">{value}</span>
    </>
  );
  const className = "flex flex-col gap-1 rounded-[14px] border px-4 py-3.5";
  return to ? (
    <Link to={to} className={`${className} hover:bg-muted`}>
      {body}
    </Link>
  ) : (
    <div className={className}>{body}</div>
  );
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="flex flex-col gap-3">
      <h2 className="text-[17px] font-bold">{title}</h2>
      <div className="grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-5">{children}</div>
    </section>
  );
}

function minutesLabel(minutes: number): string {
  if (minutes < 60) return `${minutes}분`;
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return rest === 0 ? `${hours}시간` : `${hours}시간 ${rest}분`;
}

// 관리자 첫 화면. 처리할 일과 기획서 16장의 핵심 지표 중 지금 데이터로 셀 수 있는 것만 보인다.
export function AdminDashboardPage() {
  const [data, setData] = useState<AdminDashboard | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let ignore = false;
    getDashboard()
      .then((row) => {
        if (!ignore) setData(row);
      })
      .catch(() => {
        if (!ignore) setError("대시보드를 불러오지 못했습니다.");
      });
    return () => {
      ignore = true;
    };
  }, []);

  const count = (value: number) => value.toLocaleString();

  return (
    <AdminLayout
      pendingCount={data?.pendingReviewCount}
      issueCount={data?.issueLeafletCount}
      suggestionCount={data?.suggestionStoreCount}
    >
      <h1 className="text-[26px] font-bold">대시보드</h1>
      {error && <ErrorAlert message={error} />}
      {data && (
        <div className="flex flex-col gap-8">
          <Section title="처리할 일">
            <Stat
              label="승인 대기"
              value={count(data.pendingReviewCount)}
              to={ROUTES.adminReviews}
            />
            <Stat
              label="신고된 전단"
              value={count(data.issueLeafletCount)}
              to={ROUTES.adminIssues}
            />
            <Stat
              label="받은 가게 추천"
              value={count(data.suggestionStoreCount)}
              to={ROUTES.adminSuggestions}
            />
          </Section>

          <Section title="전단·가게">
            <Stat label="게시 중 전단" value={count(data.liveLeafletCount)} />
            <Stat label="새 가게 (7일)" value={count(data.newStoreCount)} />
          </Section>

          <Section title="이웃 반응 (7일)">
            <Stat label="조회" value={count(data.viewCount)} />
            <Stat label="저장" value={count(data.saveCount)} />
            <Stat label="전화" value={count(data.callCount)} />
            <Stat label="길찾기" value={count(data.directionsCount)} />
            <Stat label="공유" value={count(data.shareCount)} />
          </Section>

          <Section title={`심사 (30일, ${count(data.reviewCount)}건)`}>
            <Stat
              label="평균 심사 시간"
              value={
                data.averageReviewMinutes === null ? "-" : minutesLabel(data.averageReviewMinutes)
              }
            />
            <Stat
              label="반려율"
              value={data.rejectRate === null ? "-" : `${Math.round(data.rejectRate * 100)}%`}
            />
          </Section>

          <section className="flex flex-col gap-3">
            <div className="flex items-center justify-between gap-3">
              <h2 className="text-[17px] font-bold">오픈 동네</h2>
              <Link to={ROUTES.adminRegions} className="text-sm text-muted-foreground underline">
                지역 설정
              </Link>
            </div>
            {data.regions.length === 0 ? (
              <div className="rounded-[14px] border border-dashed border-input px-4 py-6 text-center text-sm text-muted-foreground">
                오픈 동네가 없습니다
              </div>
            ) : (
              <ul className="flex flex-col rounded-[14px] border">
                {data.regions.map((region) => (
                  <li
                    key={region.code}
                    className="flex items-center justify-between gap-3 border-b px-4 py-3 last:border-b-0"
                  >
                    <span className="font-medium">{regionLabel(region)}</span>
                    <span className="text-sm text-muted-foreground">
                      게시 중 {count(region.liveLeafletCount)}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}
    </AdminLayout>
  );
}
