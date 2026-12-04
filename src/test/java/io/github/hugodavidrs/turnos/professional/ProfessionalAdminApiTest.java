package io.github.hugodavidrs.turnos.professional;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import io.github.hugodavidrs.turnos.support.Fixtures;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import io.github.hugodavidrs.turnos.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfig.class, Fixtures.class})
class ProfessionalAdminApiTest {

    static final String HOURS = """
            {"workingHours": [
              {"day": "MONDAY", "start": "09:00", "end": "14:00"},
              {"day": "MONDAY", "start": "16:00", "end": "19:00"},
              {"day": "SATURDAY", "start": "08:00", "end": "12:00"}
            ]}
            """;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Fixtures fixtures;

    String admin;

    @BeforeEach
    void setUp() {
        admin = fixtures.bearer(fixtures.user(Role.ADMIN));
    }

    String createBody(String email) {
        return """
                {"fullName": "Dr. Nuevo", "specialty": "Pediatría", "slotMinutes": 20,
                 "email": "%s", "temporaryPassword": "temporal-123",
                 "workingHours": [{"day": "TUESDAY", "start": "10:00", "end": "12:00"}]}
                """.formatted(email);
    }

    @Test
    void elAdministradorDaDeAltaUnProfesionalConSuCuenta() throws Exception {
        var result = mvc.post().uri("/api/v1/professionals").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody("nuevo-" + UUID.randomUUID() + "@prueba.com"))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, "/api/v1/professionals/"
                        + com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id"))
                .bodyJson()
                .hasPathSatisfying("$.specialty", v -> v.assertThat().isEqualTo("Pediatría"))
                .hasPathSatisfying("$.workingHours[0].day", v -> v.assertThat().isEqualTo("TUESDAY"));
    }

    @Test
    void unPacienteNoPuedeDarDeAltaProfesionales() {
        String patient = fixtures.bearer(fixtures.user(Role.PATIENT));

        assertThat(mvc.post().uri("/api/v1/professionals").header(HttpHeaders.AUTHORIZATION, patient)
                .contentType(MediaType.APPLICATION_JSON).content(createBody("x-" + UUID.randomUUID() + "@prueba.com")))
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("sin-permiso"));
    }

    @Test
    void elProfesionalEditaSuPropioHorario() {
        Professional p = fixtures.professional();
        String self = fixtures.bearer(p.getUser());

        assertThat(mvc.put().uri("/api/v1/professionals/{id}/working-hours", p.getId())
                .header(HttpHeaders.AUTHORIZATION, self)
                .contentType(MediaType.APPLICATION_JSON).content(HOURS))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.workingHours.length()", v -> v.assertThat().isEqualTo(3))
                .hasPathSatisfying("$.workingHours[2].day", v -> v.assertThat().isEqualTo("SATURDAY"));
    }

    @Test
    void reemplazarUnBloqueQueSeEmpalmaConElAnteriorFunciona() {
        Professional p = fixtures.professional();

        // Lunes 09:00-13:00 pasa a 09:00-14:00: el bloque nuevo se cruza con el viejo.
        assertThat(mvc.put().uri("/api/v1/professionals/{id}/working-hours", p.getId())
                .header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"workingHours": [{"day": "MONDAY", "start": "09:00", "end": "14:00"}]}
                        """))
                .hasStatusOk();
    }

    @Test
    void unProfesionalNoPuedeEditarElHorarioDeOtro() {
        Professional p = fixtures.professional();
        String other = fixtures.bearer(fixtures.professional().getUser());

        assertThat(mvc.put().uri("/api/v1/professionals/{id}/working-hours", p.getId())
                .header(HttpHeaders.AUTHORIZATION, other)
                .contentType(MediaType.APPLICATION_JSON).content(HOURS))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void rechazaBloquesEmpalmados() {
        Professional p = fixtures.professional();

        assertThat(mvc.put().uri("/api/v1/professionals/{id}/working-hours", p.getId())
                .header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"workingHours": [
                          {"day": "MONDAY", "start": "09:00", "end": "12:00"},
                          {"day": "MONDAY", "start": "11:30", "end": "13:00"}
                        ]}
                        """))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("horario-empalmado"));
    }

    @Test
    void rechazaUnBloqueQueTerminaAntesDeEmpezar() {
        Professional p = fixtures.professional();

        assertThat(mvc.put().uri("/api/v1/professionals/{id}/working-hours", p.getId())
                .header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"workingHours": [{"day": "FRIDAY", "start": "15:00", "end": "09:00"}]}
                        """))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("horario-invalido"));
    }

    @Test
    void desactivarOcultaAlProfesional() {
        Professional p = fixtures.professional();

        assertThat(mvc.delete().uri("/api/v1/professionals/{id}", p.getId()).header(HttpHeaders.AUTHORIZATION, admin))
                .hasStatus(HttpStatus.NO_CONTENT);
        assertThat(mvc.get().uri("/api/v1/professionals/{id}", p.getId())).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void editarSinTokenEs401() {
        assertThat(mvc.put().uri("/api/v1/professionals/1/working-hours")
                .contentType(MediaType.APPLICATION_JSON).content(HOURS))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
