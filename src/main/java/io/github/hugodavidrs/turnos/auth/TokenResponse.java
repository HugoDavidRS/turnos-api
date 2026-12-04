package io.github.hugodavidrs.turnos.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}
