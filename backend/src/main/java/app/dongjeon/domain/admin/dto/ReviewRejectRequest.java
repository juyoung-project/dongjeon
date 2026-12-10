package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRejectRequest(
        @NotNull LeafletRejectReason reason,
        @Size(max = 200) String memo
) {
}
