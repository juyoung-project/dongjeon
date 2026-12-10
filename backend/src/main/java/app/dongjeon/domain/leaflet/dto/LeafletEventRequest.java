package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletEventSource;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LeafletEventRequest(
        @NotNull UUID eventId,
        @NotNull Integer leafletId,
        @NotNull LeafletEventType eventType,
        @NotNull UUID deviceId,
        LeafletEventSource source,
        Integer distanceM) {
}
