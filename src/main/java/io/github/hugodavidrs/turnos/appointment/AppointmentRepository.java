package io.github.hugodavidrs.turnos.appointment;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Citas que ocupan horario (no canceladas) y se cruzan con [from, to). */
    @Query("""
            select a from Appointment a
            where a.professional.id = :professionalId
              and a.status <> io.github.hugodavidrs.turnos.appointment.AppointmentStatus.CANCELLED
              and a.startsAt < :to and a.endsAt > :from
            order by a.startsAt
            """)
    List<Appointment> findActiveOverlapping(Long professionalId, Instant from, Instant to);
}
