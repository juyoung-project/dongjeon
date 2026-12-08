package app.dongjeon.domain.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 사업자등록번호와 대표자명은 진위 확인의 기준 값이라 수정하지 않는다.
public record StoreUpdateRequest(@NotBlank @Size(max = 100) String name,
                                 @NotBlank @Pattern(regexp = "^\\d{1,12}$", message = "연락처는 숫자만 12자리까지 입력할 수 있습니다.")
                                 String phone,
                                 @Size(max = 100) String businessHours,
                                 @NotBlank @Pattern(regexp = "^\\d{5}$", message = "우편번호는 숫자 5자리여야 합니다.")
                                 String zipCode,
                                 @NotBlank @Size(max = 80) String roadAddress,
                                 @Size(max = 80) String jibunAddress,
                                 @Size(max = 40) String addressDetail
) {
}
