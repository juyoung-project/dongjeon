package app.dongjeon.domain.leaflet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

// images 는 화면 순서대로의 사진 목록이다. 목록에 없는 기존 사진은 삭제된다.
public record LeafletUpdateRequest(@NotNull Integer categoryId,
                                   @NotBlank @Size(max = 40) String title,
                                   @NotBlank @Size(max = 20) String summary,
                                   @Size(max = 1000) String description,
                                   @Size(max = 200) @Pattern(regexp = "^https?://.+") String linkUrl,
                                   @NotNull LocalDate startDate,
                                   @NotNull LocalDate endDate,
                                   @NotNull List<@NotNull String> regionCodes,
                                   @NotNull @Size(max = 5) List<@NotNull LeafletImageSlot> images
) {
}
