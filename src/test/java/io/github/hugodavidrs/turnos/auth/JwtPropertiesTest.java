package io.github.hugodavidrs.turnos.auth;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    @Test
    void exigeUnSecretoDeAlMenos32Bytes() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new JwtProperties("corto", Duration.ofHours(2), "turnos-api"))
                .withMessageContaining("JWT_SECRET");
        assertThatIllegalStateException()
                .isThrownBy(() -> new JwtProperties(null, Duration.ofHours(2), "turnos-api"));
        assertThatNoException()
                .isThrownBy(() -> new JwtProperties("x".repeat(32), Duration.ofHours(2), "turnos-api"));
    }
}
