package io.github.hugodavidrs.turnos.appointment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import io.github.hugodavidrs.turnos.auth.CurrentUser;
import io.github.hugodavidrs.turnos.common.ConflictException;
import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.support.Fixtures;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import io.github.hugodavidrs.turnos.user.Role;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Varios pacientes piden el mismo hueco en el mismo instante. Todos pasan la comprobación previa
 * (el hueco se ve libre), así que quien decide es la restricción EXCLUDE de PostgreSQL:
 * exactamente una reserva gana y las demás reciben "horario-ocupado". Antes del candado por
 * profesional, a veces PostgreSQL abortaba una inserción con un deadlock y salía un 500.
 */
@SpringBootTest
@Import({TestcontainersConfig.class, Fixtures.class})
class ConcurrentBookingTest {

    static final int PATIENTS = 8;

    @Autowired
    AppointmentService service;

    @Autowired
    AppointmentRepository appointments;

    @Autowired
    Fixtures fixtures;

    @RepeatedTest(10)
    void soloUnaReservaGanaElMismoHueco() throws Exception {
        Professional professional = fixtures.professional();
        var request = new AppointmentRequests.Book(professional.getId(),
                OffsetDateTime.parse("2026-12-09T10:00:00-06:00"), null);
        List<CurrentUser> patients = new ArrayList<>();
        for (int i = 0; i < PATIENTS; i++) {
            patients.add(new CurrentUser(fixtures.user(Role.PATIENT).getId(), Role.PATIENT));
        }

        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(PATIENTS)) {
            for (CurrentUser patient : patients) {
                Callable<String> attempt = () -> {
                    start.await();
                    try {
                        service.book(request, patient);
                        return "ok";
                    } catch (ConflictException ex) {
                        return ex.code();
                    }
                };
                results.add(pool.submit(attempt));
            }
            start.countDown();
        }

        List<String> outcomes = new ArrayList<>();
        for (Future<String> f : results) {
            outcomes.add(f.get());
        }
        assertThat(outcomes).containsOnlyOnce("ok");
        assertThat(outcomes).filteredOn(o -> !o.equals("ok")).containsOnly("horario-ocupado").hasSize(PATIENTS - 1);
        assertThat(appointments.findActiveOverlapping(professional.getId(),
                request.start().toInstant(), request.start().toInstant().plusSeconds(1800))).hasSize(1);
    }
}
