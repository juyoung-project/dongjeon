package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletEventType;

import java.time.LocalDateTime;

public record EventStatsRow(LeafletEventType eventType, LocalDateTime occurredAt) {
}
