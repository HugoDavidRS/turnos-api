package io.github.hugodavidrs.turnos.auth;

import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;

public record UserResponse(long id, String email, String fullName, Role role) {

    public static UserResponse of(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }
}
