package app.dongjeon.domain.admin.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// 지우지 않은 업종 id 전체를 새 순서로 보낸다.
public record CategoryOrderChangeRequest(@NotEmpty List<@NotNull Integer> ids) {
}
