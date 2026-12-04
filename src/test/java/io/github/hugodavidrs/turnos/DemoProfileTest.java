package io.github.hugodavidrs.turnos;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;

import javax.sql.DataSource;

import io.github.hugodavidrs.turnos.professional.ProfessionalRepository;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import io.github.hugodavidrs.turnos.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** Verifica que la migración de datos de ejemplo siga aplicando sobre el esquema actual. */
@SpringBootTest
@ActiveProfiles("demo")
@Import(TestcontainersConfig.class)
@Transactional
class DemoProfileTest {

    @Autowired
    ProfessionalRepository professionals;

    @Autowired
    UserRepository users;

    @Autowired
    DataSource dataSource;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void cargaLosProfesionalesYSusHorarios() {
        var page = professionals.search(null, Pageable.unpaged());
        assertThat(page.getContent())
                .extracting(p -> p.getSpecialty())
                .containsExactlyInAnyOrder("Nutrición", "Psicología", "Fisioterapia");

        var nutricion = professionals.search("nutrición", Pageable.unpaged()).getContent().getFirst();
        var full = professionals.findWithHoursById(nutricion.getId()).orElseThrow();
        assertThat(full.hoursOn(DayOfWeek.TUESDAY)).hasSize(2);
        assertThat(full.hoursOn(DayOfWeek.SUNDAY)).isEmpty();
    }

    @Test
    void cargaLasCuentasDeEjemplo() {
        assertThat(users.findByEmail("SOFIA@ejemplo.com")).isPresent();
        assertThat(users.count()).isEqualTo(6);
    }

    @Test
    void elScriptDeEjemploEsIdempotente() {
        Integer hoursBefore = jdbc.queryForObject("select count(*) from working_hours", Integer.class);

        new ResourceDatabasePopulator(new ClassPathResource("db/demo/R__datos_demo.sql")).execute(dataSource);

        assertThat(users.count()).isEqualTo(6);
        assertThat(professionals.count()).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from working_hours", Integer.class)).isEqualTo(hoursBefore);
    }
}
