package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LeafletIssueCreateRequest(
        @NotNull LeafletIssueReason reason,
        @Size(max = 300) String detail
) {
}
