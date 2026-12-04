package io.github.hugodavidrs.turnos;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class OpenApiDocsTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void publicaLaEspecificacionConTodosLosEndpoints() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.info.title", v -> v.assertThat().isEqualTo("turnos-api"))
                .hasPath("$.paths['/api/v1/appointments']")
                .hasPath("$.paths['/api/v1/professionals/{id}/availability']")
                .hasPath("$.paths['/api/v1/auth/login']")
                .hasPathSatisfying("$.components.securitySchemes.bearer.scheme", v -> v.assertThat().isEqualTo("bearer"));
    }

    @Test
    void swaggerUiEsPublico() {
        assertThat(mvc.get().uri("/swagger-ui/index.html")).hasStatusOk();
    }
}
