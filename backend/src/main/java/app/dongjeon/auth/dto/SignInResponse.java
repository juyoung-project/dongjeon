package app.dongjeon.auth.dto;

import app.dongjeon.domain.user.entity.UserRole;

public record SignInResponse(
        String token,
        String name,
        UserRole role
) {
}
