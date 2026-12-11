package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// leafletCounts 는 작성 중(DRAFT)과 개수가 0인 단계를 뺀다. suspend* 는 정지 중일 때만 채운다.
// otherStores 는 같은 사장님의 지우지 않은 다른 가게, 등록순.
public record AdminStoreDetailResponse(StoreResponse store, String ownerName, String ownerEmail, String ownerPhone,
                                       LocalDateTime createdAt, Map<LeafletPhase, Long> leafletCounts,
                                       String suspendReason, LocalDateTime suspendedAt, Integer suspendedBy,
                                       List<StoreSummaryResponse> otherStores) {
}
