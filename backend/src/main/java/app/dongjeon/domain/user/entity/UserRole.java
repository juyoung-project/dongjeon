package app.dongjeon.domain.user.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserRole {
    USER("일반"),
    MERCHANT("사장님"),
    ADMIN("관리자");

    private final String label;
}
