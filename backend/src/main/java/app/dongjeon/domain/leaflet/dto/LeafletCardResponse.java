package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.Leaflet;

import java.time.LocalDateTime;

public record LeafletCardResponse(
        Integer id,
        String categoryCode,
        String title,
        String summary,
        String storeName,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String coverImageUrl,
        Integer distanceM,
        boolean saved
) {

    public static LeafletCardResponse of(Leaflet leaflet, String coverImageUrl, Integer distanceM, boolean saved) {
        return new LeafletCardResponse(leaflet.getId(), leaflet.getCategory().getCode(), leaflet.getTitle(),
                leaflet.getSummary(), leaflet.getStore().getName(), leaflet.getStartAt(), leaflet.getEndAt(),
                coverImageUrl, distanceM, saved);
    }
}
