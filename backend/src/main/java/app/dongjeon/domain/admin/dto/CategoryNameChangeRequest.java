package app.dongjeon.domain.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryNameChangeRequest(@NotNull @Size(max = 10) String name) {
}
