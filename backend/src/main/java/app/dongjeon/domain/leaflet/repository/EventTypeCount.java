package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletEventType;

public record EventTypeCount(LeafletEventType eventType, long count) {
}
