package app.dongjeon.domain.admin.dto;

import jakarta.validation.constraints.NotNull;

public record RegionOpenChangeRequest(@NotNull Boolean open) {
}
