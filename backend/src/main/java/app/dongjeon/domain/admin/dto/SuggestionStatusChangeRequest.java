package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// 묶음 하나(동, 정규화 이름, 현재 상태)의 상태를 바꾼다.
public record SuggestionStatusChangeRequest(
        @NotNull @Pattern(regexp = "\\d{10}") String regionCode,
        @NotBlank String normalizedName,
        @NotNull StoreSuggestionStatus fromStatus,
        @NotNull StoreSuggestionStatus toStatus
) {
}
