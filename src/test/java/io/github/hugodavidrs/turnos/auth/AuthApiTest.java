package io.github.hugodavidrs.turnos.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import io.github.hugodavidrs.turnos.support.Fixtures;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import io.github.hugodavidrs.turnos.user.Role;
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
class AuthApiTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    AuthService auth;

    @Autowired
    Fixtures fixtures;

    static String email() {
        return "persona-" + UUID.randomUUID() + "@prueba.com";
    }

    MockMvcTester.MockMvcRequestBuilder postJson(String uri, String json) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    @Test
    void registraUnPacienteYDevuelveSuToken() {
        String email = email();

        var result = postJson("/api/v1/auth/register", """
                {"email": "%s", "password": "contraseña-segura", "fullName": "Sofía Ramírez"}
                """.formatted(email)).exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED).bodyJson()
                .hasPathSatisfying("$.tokenType", v -> v.assertThat().isEqualTo("Bearer"))
                .hasPathSatisfying("$.expiresIn", v -> v.assertThat().isEqualTo(7200))
                .hasPathSatisfying("$.user.role", v -> v.assertThat().isEqualTo("PATIENT"))
                .hasPathSatisfying("$.user.email", v -> v.assertThat().isEqualTo(email))
                .doesNotHavePath("$.user.passwordHash");
    }

    @Test
    void elCorreoSeGuardaEnMinusculasYNoSePuedeRepetir() {
        String email = email();
        auth.createUser(email, "contraseña-segura", "Primera", Role.PATIENT);

        assertThat(postJson("/api/v1/auth/register", """
                {"email": "%s", "password": "otra-contraseña", "fullName": "Segunda"}
                """.formatted(email.toUpperCase())))
                .hasStatus(HttpStatus.CONFLICT).bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("correo-registrado"));
    }

    @Test
    void validaElCuerpoDelRegistro() {
        assertThat(postJson("/api/v1/auth/register", """
                {"email": "no-es-correo", "password": "corta", "fullName": ""}
                """))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void iniciaSesionYConsultaSuPerfil() throws Exception {
        String email = email();
        auth.createUser(email, "contraseña-segura", "Diego Hernández", Role.PATIENT);

        var login = postJson("/api/v1/auth/login", """
                {"email": "%s", "password": "contraseña-segura"}
                """.formatted(email)).exchange();
        assertThat(login).hasStatusOk();
        String token = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        assertThat(mvc.get().uri("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .hasStatusOk().bodyJson()
                .hasPathSatisfying("$.fullName", v -> v.assertThat().isEqualTo("Diego Hernández"));
    }

    @Test
    void contraseñaIncorrectaYCorreoInexistenteDanLaMismaRespuesta() throws Exception {
        String email = email();
        auth.createUser(email, "contraseña-segura", "Alguien", Role.PATIENT);

        var wrongPassword = postJson("/api/v1/auth/login", """
                {"email": "%s", "password": "otra"}
                """.formatted(email)).exchange();
        var unknownEmail = postJson("/api/v1/auth/login", """
                {"email": "%s", "password": "otra"}
                """.formatted(email())).exchange();

        assertThat(wrongPassword).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(unknownEmail).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(wrongPassword.getResponse().getContentAsString())
                .isEqualTo(unknownEmail.getResponse().getContentAsString());
    }

    @Test
    void sinTokenResponde401ConProblemDetail() {
        assertThat(mvc.get().uri("/api/v1/auth/me"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .hasHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .hasPathSatisfying("$.code", v -> v.assertThat().isEqualTo("no-autenticado"));
    }

    @Test
    void unTokenAlteradoSeRechaza() {
        String bearer = fixtures.bearer(fixtures.user(Role.PATIENT));
        // Cambia un carácter de la firma
        String tampered = bearer.substring(0, bearer.length() - 2) + (bearer.endsWith("A") ? "BB" : "AA");

        assertThat(mvc.get().uri("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, tampered))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void lasRutasPublicasNoPidenToken() {
        assertThat(mvc.get().uri("/api/v1/professionals")).hasStatusOk();
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }
}
