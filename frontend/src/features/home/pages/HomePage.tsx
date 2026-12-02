import { AppShell } from "@/components/layout/AppShell";
import { PageHeader } from "@/components/layout/PageHeader";
import { EmptyState } from "@/components/common/EmptyState";

export function HomePage() {
  return (
    <AppShell>
      <div className="space-y-6">
        <PageHeader title="홈" />
        <EmptyState title="아직 표시할 전단지가 없습니다." />
      </div>
    </AppShell>
  );
}
