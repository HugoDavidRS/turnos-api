package io.github.hugodavidrs.turnos.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpos de las peticiones de autenticación. */
public final class AuthRequests {

    private AuthRequests() {
    }

    /** BCrypt solo usa los primeros 72 bytes, por eso el máximo. */
    public record Register(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName) {
    }

    public record Login(@NotBlank String email, @NotBlank String password) {
    }
}
