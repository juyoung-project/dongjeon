import { Button } from "@/components/ui/button";

interface PagerProps {
  page: number;
  totalPages: number;
  totalElements: number;
  onChange: (page: number) => void;
}

export function Pager({ page, totalPages, totalElements, onChange }: PagerProps) {
  return (
    <div className="flex items-center justify-between gap-3">
      <p className="text-sm text-muted-foreground">총 {totalElements.toLocaleString()}건</p>
      {totalPages > 1 && (
        <div className="flex items-center gap-2">
          <Button variant="outline" disabled={page === 0} onClick={() => onChange(page - 1)}>
            이전
          </Button>
          <span className="min-w-12 text-center text-sm tabular-nums">
            {page + 1} / {totalPages}
          </span>
          <Button
            variant="outline"
            disabled={page + 1 >= totalPages}
            onClick={() => onChange(page + 1)}
          >
            다음
          </Button>
        </div>
      )}
    </div>
  );
}
