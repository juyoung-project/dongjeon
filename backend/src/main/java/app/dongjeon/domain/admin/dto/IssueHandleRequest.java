package app.dongjeon.domain.admin.dto;

import jakarta.validation.constraints.Size;

// 메모는 관리자 내부용이라 사장님에게 보이지 않는다.
public record IssueHandleRequest(
        @Size(max = 200) String memo
) {
}
