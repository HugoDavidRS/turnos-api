package io.github.hugodavidrs.turnos.professional;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.hugodavidrs.turnos.support.Fixtures;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfig.class, Fixtures.class})
class ProfessionalApiTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Fixtures fixtures;

    @Test
    void listaProfesionalesFiltrandoPorEspecialidadSinImportarMayusculas() {
        fixtures.professional("Odontología", 40);

        assertThat(mvc.get().uri("/api/v1/professionals?specialty=odontología"))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.content[0].specialty", v -> v.assertThat().isEqualTo("Odontología"))
                .hasPathSatisfying("$.content[0].slotMinutes", v -> v.assertThat().isEqualTo(40))
                .doesNotHavePath("$.content[0].workingHours")
                .hasPathSatisfying("$.page", v -> v.assertThat().isEqualTo(0));
    }

    @Test
    void devuelveElDetalleConSuHorarioOrdenado() {
        Professional p = fixtures.professional();

        assertThat(mvc.get().uri("/api/v1/professionals/{id}", p.getId()))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.workingHours.length()", v -> v.assertThat().isEqualTo(5))
                .hasPathSatisfying("$.workingHours[0].day", v -> v.assertThat().isEqualTo("MONDAY"))
                .hasPathSatisfying("$.workingHours[0].start", v -> v.assertThat().isEqualTo("09:00:00"));
    }

    @Test
    void unProfesionalInexistenteDevuelveProblemDetail() {
        assertThat(mvc.get().uri("/api/v1/professionals/999999"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("no-encontrado"))
                .hasPathSatisfying("$.detail", v -> v.assertThat().isEqualTo("Profesional 999999 no existe"));
    }

    @Test
    void calculaLosHuecosLibresDelDia() {
        Professional p = fixtures.professional();

        // Martes 8 de diciembre de 2026, de 09:00 a 13:00 en huecos de 30 min.
        assertThat(mvc.get().uri("/api/v1/professionals/{id}/availability?date=2026-12-08", p.getId()))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.zone", v -> v.assertThat().isEqualTo("America/Mexico_City"))
                .hasPathSatisfying("$.slots.length()", v -> v.assertThat().isEqualTo(8))
                .hasPathSatisfying("$.slots[0].start", v -> v.assertThat().isEqualTo("2026-12-08T09:00:00-06:00"))
                .hasPathSatisfying("$.slots[7].end", v -> v.assertThat().isEqualTo("2026-12-08T13:00:00-06:00"));
    }

    @Test
    void hoyNoOfreceHuecosDentroDeLaAnticipacionMinima() {
        Professional p = fixtures.professional();

        // El reloj de prueba marca lunes 7 a las 08:00; con 1 h de anticipación, 09:00 aún se ofrece.
        assertThat(mvc.get().uri("/api/v1/professionals/{id}/availability?date=2026-12-07", p.getId()))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.slots[0].start", v -> v.assertThat().isEqualTo("2026-12-07T09:00:00-06:00"));
    }

    @Test
    void unDiaSinHorarioNoTieneHuecos() {
        Professional p = fixtures.professional();

        assertThat(mvc.get().uri("/api/v1/professionals/{id}/availability?date=2026-12-12", p.getId()))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.slots.length()", v -> v.assertThat().isEqualTo(0));
    }

    @Test
    void unaFechaPasadaEsUnErrorDeNegocio() {
        Professional p = fixtures.professional();

        assertThat(mvc.get().uri("/api/v1/professionals/{id}/availability?date=2026-12-01", p.getId()))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("fecha-pasada"));
    }

    @Test
    void unaFechaDemasiadoLejanaEsUnErrorDeNegocio() {
        Professional p = fixtures.professional();

        assertThat(mvc.get().uri("/api/v1/professionals/{id}/availability?date=2027-06-01", p.getId()))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("fecha-lejana"));
    }

    @Test
    void unaFechaMalFormadaEs400() {
        assertThat(mvc.get().uri("/api/v1/professionals/1/availability?date=mañana"))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }
}
