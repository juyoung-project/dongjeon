import { useState, type ReactNode } from "react";
import { CircleHelp, X } from "lucide-react";
import { Button } from "@/components/ui/button";

interface PageHeaderProps {
  title: string;
  description?: ReactNode;
  actions?: ReactNode;
  // 제목 옆 '?' 로 펼치는 화면 안내. 기본은 접어 두어 익숙한 사람의 화면을 가리지 않는다.
  help?: string[];
}

export function PageHeader({ title, description, actions, help }: PageHeaderProps) {
  const [helpOpen, setHelpOpen] = useState(false);

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div className="min-w-0 space-y-1">
          <div className="flex items-center gap-1">
            <h1 className="text-2xl font-bold tracking-tight">{title}</h1>
            {help && (
              <Button
                variant="ghost"
                size="icon"
                className="text-muted-foreground"
                aria-label={`${title} 화면 안내`}
                aria-expanded={helpOpen}
                onClick={() => setHelpOpen((open) => !open)}
              >
                <CircleHelp className="size-4" />
              </Button>
            )}
          </div>
          {description && <p className="text-sm text-muted-foreground">{description}</p>}
        </div>
        {actions && <div className="flex shrink-0 items-center gap-2">{actions}</div>}
      </div>
      {help && helpOpen && (
        <section
          className="flex gap-2 rounded-lg border bg-muted/40 p-3 text-sm"
          aria-label={`${title} 화면 안내`}
        >
          <ul className="flex-1 list-disc space-y-1 pl-4 text-muted-foreground">
            {help.map((line) => (
              <li key={line}>{line}</li>
            ))}
          </ul>
          <Button
            variant="ghost"
            size="icon"
            className="size-7 shrink-0"
            aria-label="안내 닫기"
            onClick={() => setHelpOpen(false)}
          >
            <X className="size-4" />
          </Button>
        </section>
      )}
    </div>
  );
}
