package app.dongjeon.domain.user.dto;

public record UserCreateRequest(String email, String password, String name) {}
