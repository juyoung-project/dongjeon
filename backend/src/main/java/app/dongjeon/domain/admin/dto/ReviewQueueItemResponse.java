package app.dongjeon.domain.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ReviewQueueItemResponse(
        Integer reviewId,
        Integer leafletId,
        LocalDateTime requestedAt,
        String categoryCode,
        String title,
        String summary,
        String description,
        String linkUrl,
        LocalDateTime startAt,
        LocalDateTime endAt,
        List<String> imageUrls,
        List<ReviewRegionResponse> regions,
        Integer storeId,
        String storeName,
        String storeAddress,
        String storePhone,
        // 그 가게에서 승인된 적 있는 전단이 없음
        boolean firstLeaflet,
        // 게시 중 수정으로 다시 들어온 건
        boolean reReview,
        // 이 전단에 받음 상태로 남은 신고(오래된 순). 심사하며 함께 판단한다.
        List<IssueResponse> issues
) {
}
