package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.store.entity.StoreStatus;

import java.time.LocalDateTime;
import java.util.List;

// 받음 상태 신고를 전단 단위로 묶은 한 건. 사유별 건수는 issues 로 센다.
public record IssueQueueItemResponse(
        Integer leafletId,
        LeafletPhase phase,
        String categoryCode,
        String title,
        String summary,
        String description,
        String linkUrl,
        LocalDateTime startAt,
        LocalDateTime endAt,
        List<String> imageUrls,
        Integer storeId,
        String storeName,
        String storePhone,
        StoreStatus storeStatus,
        // 오래된 순
        List<IssueResponse> issues,
        // 게시 중·예약일 때만 내릴 수 있다
        boolean hideable
) {
}
