import type { AdminIssue } from "@/features/admin/types";
import { agoLabel } from "@/features/admin/format";
import { ISSUE_REASON_LABELS, type IssueReason } from "@/features/leaflets/types";

interface IssueSummaryProps {
  issues: AdminIssue[];
  note?: string;
}

// 받은 신고의 사유별 건수와 신고 하나하나. 신고 화면과 심사 화면이 같이 쓴다.
export function IssueSummary({ issues, note }: IssueSummaryProps) {
  const counts = new Map<IssueReason, number>();
  issues.forEach((issue) => counts.set(issue.reason, (counts.get(issue.reason) ?? 0) + 1));

  return (
    <div className="flex flex-col gap-2 rounded-xl border border-destructive/30 bg-destructive-soft px-4 py-3.5 text-sm">
      <span className="font-bold text-destructive">
        받은 신고 {issues.length}건 ·{" "}
        {[...counts].map(([reason, count]) => `${ISSUE_REASON_LABELS[reason]} ${count}`).join(", ")}
      </span>
      {note && <span className="text-secondary-foreground">{note}</span>}
      <ul className="flex flex-col gap-1.5">
        {issues.map((issue) => (
          <li key={issue.id} className="flex flex-col gap-0.5 rounded-lg bg-background px-3 py-2">
            <span className="flex flex-wrap gap-x-2 text-[13px] text-muted-foreground">
              <span className="font-bold text-foreground">{ISSUE_REASON_LABELS[issue.reason]}</span>
              <span>{agoLabel(issue.createdAt)}</span>
              <span>{issue.loggedIn ? "회원" : "비회원"}</span>
            </span>
            {issue.detail && <span className="whitespace-pre-line">{issue.detail}</span>}
          </li>
        ))}
      </ul>
    </div>
  );
}
