package io.github.hugodavidrs.turnos.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuración de los tokens. El secreto llega por la variable de entorno {@code JWT_SECRET}
 * y nunca se guarda en el repositorio.
 *
 * @param secret clave HMAC; al menos 32 bytes (256 bits) como exige HS256
 * @param ttl    vigencia del token
 * @param issuer valor del claim {@code iss}, que también se valida al leer
 */
@ConfigurationProperties("turnos.jwt")
public record JwtProperties(String secret, @DefaultValue("2h") Duration ttl,
        @DefaultValue("turnos-api") String issuer) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "turnos.jwt.secret (JWT_SECRET) debe tener al menos 32 bytes; genera uno con: "
                            + "openssl rand -base64 48");
        }
    }

    byte[] secretBytes() {
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}
