package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.store.dto.StoreResponse;

import java.time.LocalDateTime;
import java.util.Map;

// leafletCounts 는 작성 중(DRAFT)과 개수가 0인 단계를 뺀다. suspend* 는 정지 중일 때만 채운다.
public record AdminStoreDetailResponse(StoreResponse store, String ownerName, String ownerEmail, String ownerPhone,
                                       LocalDateTime createdAt, Map<LeafletPhase, Long> leafletCounts,
                                       String suspendReason, LocalDateTime suspendedAt, Integer suspendedBy) {
}
