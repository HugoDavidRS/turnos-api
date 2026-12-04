package io.github.hugodavidrs.turnos.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.ProblemDetail;

class ApiExceptionHandlerTest {

    @Test
    void unDeadlockDeLaBaseEsUn409QueSePuedeReintentar() {
        ProblemDetail problem = new ApiExceptionHandler()
                .pessimisticLock(new CannotAcquireLockException("ERROR: deadlock detected"));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getProperties()).containsEntry("code", "conflicto-concurrente");
        assertThat(problem.getType().toString()).endsWith("#conflicto-concurrente");
        assertThat(problem.getDetail()).doesNotContain("deadlock");
    }
}
