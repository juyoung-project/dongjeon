package app.dongjeon.domain.user.dto;

import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;

public record UserMeResponse(Integer id, String name, String email, UserRole role) {

    public static UserMeResponse from(User user) {
        return new UserMeResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
