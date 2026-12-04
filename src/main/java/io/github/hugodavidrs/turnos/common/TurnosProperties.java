package io.github.hugodavidrs.turnos.common;

import java.time.Duration;
import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Reglas de negocio configurables desde {@code application.yml} con el prefijo {@code turnos}.
 *
 * @param zone        zona horaria en la que trabajan los consultorios; los horarios
 *                    semanales se interpretan en ella
 * @param minNotice   anticipación mínima para reservar (no se ofrecen huecos que empiezan antes)
 * @param maxDaysAhead hasta cuántos días en el futuro se puede consultar o reservar
 * @param cancelNotice un paciente solo puede cancelar con al menos esta anticipación
 */
@ConfigurationProperties("turnos")
public record TurnosProperties(
        @DefaultValue("America/Mexico_City") ZoneId zone,
        @DefaultValue("1h") Duration minNotice,
        @DefaultValue("60") int maxDaysAhead,
        @DefaultValue("12h") Duration cancelNotice) {
}
