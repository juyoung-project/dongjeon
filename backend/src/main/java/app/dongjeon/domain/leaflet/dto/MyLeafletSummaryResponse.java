package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;

import java.time.LocalDateTime;

public record MyLeafletSummaryResponse(Integer id, String categoryCode, String title, String summary,
                                       LeafletPhase phase, LocalDateTime startAt, LocalDateTime endAt,
                                       int viewCount, int saveCount, String coverImageUrl,
                                       LocalDateTime requestedAt, LeafletRejectReason rejectReason,
                                       String rejectMemo) {
}
