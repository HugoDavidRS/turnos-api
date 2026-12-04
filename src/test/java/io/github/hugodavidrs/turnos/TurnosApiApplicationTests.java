package io.github.hugodavidrs.turnos;

import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfig.class)
class TurnosApiApplicationTests {

    @Test
    void contextLoads() {
    }
}
