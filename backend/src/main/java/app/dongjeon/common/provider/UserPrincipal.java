package app.dongjeon.common.provider;

import app.dongjeon.domain.user.entity.UserRole;

// role 은 요청마다 DB 에서 읽은 현재 역할이다.
public record UserPrincipal(
        Integer userId,
        UserRole role
) {

    // Spring Security 권한 이름(ROLE_USER, ROLE_MERCHANT, ROLE_ADMIN)
    public String authority() {
        return "ROLE_" + role.name();
    }
}
