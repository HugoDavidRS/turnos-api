package io.github.hugodavidrs.turnos.common;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Un {@link Clock} inyectable hace que las reglas de tiempo se puedan probar con una hora fija. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(TurnosProperties.class)
class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
