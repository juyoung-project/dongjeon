package app.dongjeon.domain.suggestion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StoreSuggestionCreateRequest(
        @NotNull @Pattern(regexp = "\\d{10}") String regionCode,
        @NotNull @Size(max = 50) String storeName,
        @Size(max = 200) String memo
) {
}
