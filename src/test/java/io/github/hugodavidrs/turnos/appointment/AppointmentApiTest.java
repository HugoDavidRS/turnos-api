package io.github.hugodavidrs.turnos.appointment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalTime;

import com.jayway.jsonpath.JsonPath;
import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.support.Fixtures;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** El reloj de prueba marca lunes 7 de diciembre de 2026, 08:00 en Ciudad de México. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfig.class, Fixtures.class})
class AppointmentApiTest {

    static final String TUESDAY_9 = "2026-12-08T09:00:00-06:00";
    static final String TODAY_9 = "2026-12-07T09:00:00-06:00";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Fixtures fixtures;

    @Autowired
    AppointmentRepository appointments;

    Professional professional;
    User patient;
    String patientToken;

    @BeforeEach
    void setUp() {
        professional = fixtures.professional();
        patient = fixtures.user(Role.PATIENT);
        patientToken = fixtures.bearer(patient);
    }

    MvcTestResult book(String token, long professionalId, String start) {
        return mvc.post().uri("/api/v1/appointments").header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"professionalId": %d, "start": "%s", "reason": "  Primera consulta  "}
                        """.formatted(professionalId, start))
                .exchange();
    }

    long bookOk(String token, String start) throws Exception {
        var result = book(token, professional.getId(), start);
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    MvcTestResult post(String uri, String token) {
        return mvc.post().uri(uri).header(HttpHeaders.AUTHORIZATION, token).exchange();
    }

    @Test
    void reservaUnHuecoYDejaDeOfrecerse() throws Exception {
        var result = book(patientToken, professional.getId(), TUESDAY_9);

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, "/api/v1/appointments/"
                        + JsonPath.read(result.getResponse().getContentAsString(), "$.id"))
                .bodyJson()
                .hasPathSatisfying("$.status", v -> v.assertThat().isEqualTo("BOOKED"))
                .hasPathSatisfying("$.start", v -> v.assertThat().isEqualTo(TUESDAY_9))
                .hasPathSatisfying("$.end", v -> v.assertThat().isEqualTo("2026-12-08T09:30:00-06:00"))
                .hasPathSatisfying("$.reason", v -> v.assertThat().isEqualTo("Primera consulta"))
                .hasPathSatisfying("$.patient.id", v -> v.assertThat().isEqualTo(patient.getId().intValue()));

        assertThat(mvc.get().uri("/api/v1/professionals/{id}/availability?date=2026-12-08", professional.getId()))
                .bodyJson()
                .hasPathSatisfying("$.slots.length()", v -> v.assertThat().isEqualTo(7))
                .hasPathSatisfying("$.slots[0].start", v -> v.assertThat().isEqualTo("2026-12-08T09:30:00-06:00"));
    }

    @Test
    void aceptaLaMismaHoraExpresadaEnUtc() {
        assertThat(book(patientToken, professional.getId(), "2026-12-08T15:00:00Z"))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .hasPathSatisfying("$.start", v -> v.assertThat().isEqualTo(TUESDAY_9));
    }

    @Test
    void unHorarioYaReservadoDa409() throws Exception {
        bookOk(patientToken, TUESDAY_9);
        String other = fixtures.bearer(fixtures.user(Role.PATIENT));

        assertThat(book(other, professional.getId(), TUESDAY_9))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("horario-ocupado"));
    }

    @Test
    void unaHoraFueraDeLaRejillaDa422() {
        assertThat(book(patientToken, professional.getId(), "2026-12-08T09:10:00-06:00"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("hueco-invalido"));
    }

    @Test
    void respetaLaAnticipacionMinima() {
        Professional early = fixtures.professional("Medicina general", 30, LocalTime.of(8, 0), LocalTime.of(12, 0));

        assertThat(book(patientToken, early.getId(), "2026-12-07T08:30:00-06:00"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("anticipacion-insuficiente"));
    }

    @Test
    void unPacienteNoPuedeEstarEnDosCitasALaVez() throws Exception {
        bookOk(patientToken, TUESDAY_9);
        Professional other = fixtures.professional("Psicología", 30);

        assertThat(book(patientToken, other.getId(), TUESDAY_9))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("paciente-ocupado"));
    }

    @Test
    void soloLosPacientesReservan() {
        String professionalToken = fixtures.bearer(professional.getUser());

        assertThat(book(professionalToken, professional.getId(), TUESDAY_9)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void validaElCuerpo() {
        assertThat(mvc.post().uri("/api/v1/appointments").header(HttpHeaders.AUTHORIZATION, patientToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"professionalId\": null}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void listaSoloLasCitasPropias() throws Exception {
        bookOk(patientToken, TUESDAY_9);
        bookOk(patientToken, "2026-12-09T10:00:00-06:00");
        bookOk(fixtures.bearer(fixtures.user(Role.PATIENT)), "2026-12-10T10:00:00-06:00");

        assertThat(mvc.get().uri("/api/v1/appointments/mine").header(HttpHeaders.AUTHORIZATION, patientToken))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.totalElements", v -> v.assertThat().isEqualTo(2))
                .hasPathSatisfying("$.content[0].start", v -> v.assertThat().isEqualTo("2026-12-09T10:00:00-06:00"));
    }

    @Test
    void laCitaDeOtroPacienteNoExisteParaMi() throws Exception {
        long id = bookOk(patientToken, TUESDAY_9);
        String stranger = fixtures.bearer(fixtures.user(Role.PATIENT));

        assertThat(mvc.get().uri("/api/v1/appointments/{id}", id).header(HttpHeaders.AUTHORIZATION, stranger))
                .hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.get().uri("/api/v1/appointments/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, fixtures.bearer(professional.getUser())))
                .hasStatusOk();
    }

    @Test
    void elPacienteCancelaConAnticipacionYElHuecoSeLibera() throws Exception {
        long id = bookOk(patientToken, TUESDAY_9);

        assertThat(post("/api/v1/appointments/" + id + "/cancel", patientToken))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.status", v -> v.assertThat().isEqualTo("CANCELLED"))
                .hasPath("$.cancelledAt");

        String other = fixtures.bearer(fixtures.user(Role.PATIENT));
        assertThat(book(other, professional.getId(), TUESDAY_9)).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void elPacienteNoPuedeCancelarConMenosDe12Horas() throws Exception {
        long id = bookOk(patientToken, TODAY_9);

        assertThat(post("/api/v1/appointments/" + id + "/cancel", patientToken))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("cancelacion-tardia"));
    }

    @Test
    void elProfesionalSiPuedeCancelarATiempoCorto() throws Exception {
        long id = bookOk(patientToken, TODAY_9);

        assertThat(post("/api/v1/appointments/" + id + "/cancel", fixtures.bearer(professional.getUser())))
                .hasStatusOk();
    }

    @Test
    void noSeCancelaDosVeces() throws Exception {
        long id = bookOk(patientToken, TUESDAY_9);
        post("/api/v1/appointments/" + id + "/cancel", patientToken);

        assertThat(post("/api/v1/appointments/" + id + "/cancel", patientToken))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("cita-no-activa"));
    }

    @Test
    void laAsistenciaSoloSeRegistraCuandoLaCitaYaEmpezo() throws Exception {
        long future = bookOk(patientToken, TUESDAY_9);
        // Una cita de la semana pasada, insertada directo en la base.
        Appointment past = appointments.save(new Appointment(professional, patient,
                Instant.parse("2026-11-30T15:00:00Z"), Instant.parse("2026-11-30T15:30:00Z"), null,
                Instant.parse("2026-11-25T15:00:00Z")));
        String professionalToken = fixtures.bearer(professional.getUser());
        String body = "{\"outcome\": \"COMPLETED\"}";

        assertThat(mvc.post().uri("/api/v1/appointments/{id}/attendance", future)
                .header(HttpHeaders.AUTHORIZATION, professionalToken)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("cita-no-iniciada"));

        assertThat(mvc.post().uri("/api/v1/appointments/{id}/attendance", past.getId())
                .header(HttpHeaders.AUTHORIZATION, professionalToken)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.status", v -> v.assertThat().isEqualTo("COMPLETED"));

        assertThat(mvc.post().uri("/api/v1/appointments/{id}/attendance", past.getId())
                .header(HttpHeaders.AUTHORIZATION, patientToken)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void elProfesionalVeSuAgendaDelDiaYOtroNo() throws Exception {
        bookOk(patientToken, TUESDAY_9);
        bookOk(fixtures.bearer(fixtures.user(Role.PATIENT)), "2026-12-08T11:00:00-06:00");

        assertThat(mvc.get().uri("/api/v1/professionals/{id}/agenda?date=2026-12-08", professional.getId())
                .header(HttpHeaders.AUTHORIZATION, fixtures.bearer(professional.getUser())))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.length()", v -> v.assertThat().isEqualTo(2))
                .hasPathSatisfying("$[0].patient.fullName", v -> v.assertThat().isEqualTo("Usuario de prueba"));

        String otherProfessional = fixtures.bearer(fixtures.professional().getUser());
        assertThat(mvc.get().uri("/api/v1/professionals/{id}/agenda?date=2026-12-08", professional.getId())
                .header(HttpHeaders.AUTHORIZATION, otherProfessional))
                .hasStatus(HttpStatus.FORBIDDEN);
    }
}
