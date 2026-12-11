package app.dongjeon.domain.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 코드는 화면 색(categoryStyle)과 필터 주소에 쓰여 영문 소문자로 시작한다.
public record CategoryCreateRequest(
        @NotNull @Pattern(regexp = "[a-z][a-z0-9_]{1,19}") String code,
        @NotNull @Size(max = 10) String name
) {
}
