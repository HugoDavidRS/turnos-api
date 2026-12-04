package io.github.hugodavidrs.turnos.appointment;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /**
     * Candado de PostgreSQL por profesional que dura hasta el fin de la transacción. Las reservas
     * para el mismo profesional se hacen en fila: la segunda espera, ve la cita ya guardada y recibe
     * "horario-ocupado". Sin él, varias inserciones simultáneas compiten en la restricción EXCLUDE y
     * PostgreSQL puede abortar una con un deadlock (40P01).
     */
    @Query(value = "select count(*) from pg_advisory_xact_lock(hashtext('turnos.reservas'), cast(:professionalId as int))",
            nativeQuery = true)
    long lockBookingsOf(Long professionalId);

    /** Citas que ocupan horario (no canceladas) y se cruzan con [from, to). */
    @Query("""
            select a from Appointment a
            where a.professional.id = :professionalId
              and a.status <> io.github.hugodavidrs.turnos.appointment.AppointmentStatus.CANCELLED
              and a.startsAt < :to and a.endsAt > :from
            order by a.startsAt
            """)
    List<Appointment> findActiveOverlapping(Long professionalId, Instant from, Instant to);

    @EntityGraph(attributePaths = {"professional", "patient"})
    @Query("""
            select a from Appointment a
            where a.patient.id = :patientId and (:status is null or a.status = :status)
            """)
    Page<Appointment> findByPatient(Long patientId, AppointmentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"professional", "professional.user", "patient"})
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findDetailedById(Long id);

    /** Agenda del profesional: todas las citas del rango, incluidas las canceladas. */
    @EntityGraph(attributePaths = {"professional", "patient"})
    @Query("""
            select a from Appointment a
            where a.professional.id = :professionalId and a.startsAt >= :from and a.startsAt < :to
            order by a.startsAt
            """)
    List<Appointment> findAgenda(Long professionalId, Instant from, Instant to);
}
