package io.github.hugodavidrs.turnos.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.support.Fixtures;
import io.github.hugodavidrs.turnos.support.TestcontainersConfig;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Prueba las restricciones EXCLUDE directamente contra PostgreSQL. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfig.class, Fixtures.class})
class AppointmentConstraintsTest {

    static final Instant T10 = Instant.parse("2026-12-08T16:00:00Z");
    static final Instant T1030 = Instant.parse("2026-12-08T16:30:00Z");
    static final Instant T1015 = Instant.parse("2026-12-08T16:15:00Z");
    static final Instant T1045 = Instant.parse("2026-12-08T16:45:00Z");
    static final Instant T11 = Instant.parse("2026-12-08T17:00:00Z");

    @Autowired
    AppointmentRepository appointments;

    @Autowired
    Fixtures fixtures;

    Professional professional;
    User patient;

    @BeforeEach
    void setUp() {
        professional = fixtures.professional();
        patient = fixtures.user(Role.PATIENT);
    }

    Appointment book(Professional p, User u, Instant from, Instant to) {
        return appointments.saveAndFlush(new Appointment(p, u, from, to, null, Instant.now()));
    }

    @Test
    void rechazaDosCitasEmpalmadasConElMismoProfesional() {
        book(professional, patient, T10, T1030);
        User other = fixtures.user(Role.PATIENT);

        assertThatThrownBy(() -> book(professional, other, T1015, T1045))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("appointments_professional_no_overlap");
    }

    @Test
    void rechazaQueUnPacienteTengaDosCitasALaVez() {
        book(professional, patient, T10, T1030);
        Professional other = fixtures.professional("Psicología", 50);

        assertThatThrownBy(() -> book(other, patient, T1015, T1045))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("appointments_patient_no_overlap");
    }

    @Test
    void permiteCitasContiguas() {
        book(professional, patient, T10, T1030);
        book(professional, fixtures.user(Role.PATIENT), T1030, T11);

        assertThat(appointments.findActiveOverlapping(professional.getId(), T10, T11)).hasSize(2);
    }

    @Test
    void unaCitaCanceladaLiberaElHorario() {
        Appointment first = book(professional, patient, T10, T1030);
        first.markCancelled(Instant.now());
        appointments.saveAndFlush(first);

        book(professional, fixtures.user(Role.PATIENT), T10, T1030);

        assertThat(appointments.findActiveOverlapping(professional.getId(), T10, T11)).hasSize(1);
    }

    @Test
    void otroProfesionalPuedeAtenderALaMismaHora() {
        book(professional, patient, T10, T1030);
        book(fixtures.professional("Psicología", 30), fixtures.user(Role.PATIENT), T10, T1030);

        assertThat(appointments.count()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void laBaseRechazaUnaCitaQueTerminaAntesDeEmpezar() {
        assertThatThrownBy(() -> book(professional, patient, T1030, T10))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
