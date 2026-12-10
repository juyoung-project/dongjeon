package app.dongjeon.domain.leaflet.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record LeafletDetailResponse(
        Integer id,
        String categoryCode,
        String categoryName,
        String title,
        String summary,
        String description,
        String linkUrl,
        LocalDateTime startAt,
        LocalDateTime endAt,
        List<String> imageUrls,
        Integer distanceM,
        boolean saved,
        int saveCount,
        String storeName,
        String storePhone,
        String storeAddress,
        String businessHours,
        BigDecimal latitude,
        BigDecimal longitude
) {
}
