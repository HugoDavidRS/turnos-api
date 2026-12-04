package io.github.hugodavidrs.turnos.auth;

import io.github.hugodavidrs.turnos.user.Role;
import org.springframework.security.oauth2.jwt.Jwt;

/** Lo que la API sabe de quien hace la petición, leído del token ya validado. */
public record CurrentUser(long id, Role role) {

    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(Long.parseLong(jwt.getSubject()), Role.valueOf(jwt.getClaimAsString("role")));
    }

    public boolean is(Role other) {
        return role == other;
    }
}
