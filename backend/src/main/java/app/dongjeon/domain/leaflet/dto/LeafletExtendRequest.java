package app.dongjeon.domain.leaflet.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record LeafletExtendRequest(@NotNull LocalDate endDate) {
}
