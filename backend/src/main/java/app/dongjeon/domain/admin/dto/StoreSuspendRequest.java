package app.dongjeon.domain.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StoreSuspendRequest(
        @NotBlank @Size(max = 200) String reason
) {
}
