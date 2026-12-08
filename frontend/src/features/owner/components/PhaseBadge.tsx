import { LEAFLET_PHASE_LABELS, type LeafletPhase } from "@/features/leaflets/types";
import { cn } from "@/lib/utils";

const PHASE_CLASS: Record<LeafletPhase, string> = {
  LIVE: "bg-success-soft text-success",
  SCHEDULED: "bg-brand-soft text-brand-strong",
  PENDING: "bg-brand-soft text-brand-strong",
  REJECTED: "bg-destructive-soft text-destructive",
  DRAFT: "bg-muted text-secondary-foreground",
  EXPIRED: "bg-muted text-secondary-foreground",
  HIDDEN: "bg-muted text-secondary-foreground",
};

export function PhaseBadge({ phase, className }: { phase: LeafletPhase; className?: string }) {
  return (
    <span
      className={cn(
        "inline-block self-start rounded-md px-2 py-0.5 text-xs font-bold md:rounded-lg md:px-2.5 md:text-[13px]",
        PHASE_CLASS[phase],
        className,
      )}
    >
      {LEAFLET_PHASE_LABELS[phase]}
    </span>
  );
}
