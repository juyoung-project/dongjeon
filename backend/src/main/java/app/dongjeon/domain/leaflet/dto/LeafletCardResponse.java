package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.Leaflet;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LeafletCardResponse(
        Integer id,
        String categoryCode,
        String title,
        String summary,
        Integer storeId,
        String storeName,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String coverImageUrl,
        Integer distanceM,
        boolean saved,
        // 지도 보기용 가게 위치. 좌표가 없는 가게는 null
        BigDecimal latitude,
        BigDecimal longitude
) {

    public static LeafletCardResponse of(Leaflet leaflet, String coverImageUrl, Integer distanceM, boolean saved) {
        return new LeafletCardResponse(leaflet.getId(), leaflet.getCategory().getCode(), leaflet.getTitle(),
                leaflet.getSummary(), leaflet.getStore().getId(), leaflet.getStore().getName(), leaflet.getStartAt(),
                leaflet.getEndAt(), coverImageUrl, distanceM, saved, leaflet.getStore().getLatitude(),
                leaflet.getStore().getLongitude());
    }
}
