package io.github.hugodavidrs.turnos.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * PostgreSQL real en un contenedor (las restricciones EXCLUDE no existen en H2) y un reloj fijo:
 * lunes 7 de diciembre de 2026, 08:00 en Ciudad de México.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    public static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    }

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }
}
