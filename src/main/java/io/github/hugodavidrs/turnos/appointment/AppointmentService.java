package io.github.hugodavidrs.turnos.appointment;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import io.github.hugodavidrs.turnos.auth.CurrentUser;
import io.github.hugodavidrs.turnos.availability.AvailabilityService;
import io.github.hugodavidrs.turnos.availability.TimeSlot;
import io.github.hugodavidrs.turnos.common.BusinessRuleException;
import io.github.hugodavidrs.turnos.common.ConflictException;
import io.github.hugodavidrs.turnos.common.NotFoundException;
import io.github.hugodavidrs.turnos.common.TurnosProperties;
import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.professional.ProfessionalRepository;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final ProfessionalRepository professionals;
    private final UserRepository users;
    private final AvailabilityService availability;
    private final TurnosProperties props;
    private final Clock clock;

    AppointmentService(AppointmentRepository appointments, ProfessionalRepository professionals,
            UserRepository users, AvailabilityService availability, TurnosProperties props, Clock clock) {
        this.appointments = appointments;
        this.professionals = professionals;
        this.users = users;
        this.availability = availability;
        this.props = props;
        this.clock = clock;
    }

    /**
     * Reserva un hueco. Las reservas del mismo profesional se serializan con un candado de la base
     * ({@link AppointmentRepository#lockBookingsOf}); la comprobación previa da mensajes claros y la
     * restricción EXCLUDE sigue siendo la garantía final de que no haya empalmes.
     */
    @Transactional
    public Appointment book(AppointmentRequests.Book req, CurrentUser who) {
        Professional professional = professionals.findWithHoursById(req.professionalId())
                .filter(Professional::isActive)
                .orElseThrow(() -> new NotFoundException("Profesional", req.professionalId()));
        appointments.lockBookingsOf(professional.getId());
        Instant start = req.start().toInstant();
        LocalDate date = start.atZone(props.zone()).toLocalDate();

        List<TimeSlot> free = availability.freeSlots(professional, date);
        TimeSlot slot = free.stream().filter(s -> s.start().equals(start)).findFirst()
                .orElseThrow(() -> unavailable(professional, date, start));

        var patient = users.findById(who.id()).orElseThrow(() -> new NotFoundException("Usuario", who.id()));
        var appointment = new Appointment(professional, patient, slot.start(), slot.end(), clean(req.reason()),
                clock.instant());
        try {
            return appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex);
        }
    }

    private RuntimeException unavailable(Professional professional, LocalDate date, Instant start) {
        boolean inSchedule = availability.scheduledSlots(professional, date).stream()
                .anyMatch(s -> s.start().equals(start));
        if (!inSchedule) {
            return new BusinessRuleException("hueco-invalido",
                    "Ese horario no está en la agenda del profesional; consulta /availability");
        }
        if (start.isBefore(clock.instant().plus(props.minNotice()))) {
            return new BusinessRuleException("anticipacion-insuficiente",
                    "Las citas se reservan con al menos " + props.minNotice().toMinutes() + " minutos de anticipación");
        }
        return new ConflictException("horario-ocupado", "Ese horario ya está reservado");
    }

    private static RuntimeException translate(DataIntegrityViolationException ex) {
        String message = String.valueOf(ex.getMostSpecificCause().getMessage());
        if (message.contains("appointments_professional_no_overlap")) {
            return new ConflictException("horario-ocupado", "Ese horario ya está reservado");
        }
        if (message.contains("appointments_patient_no_overlap")) {
            return new ConflictException("paciente-ocupado", "Ya tienes otra cita a esa hora");
        }
        return ex;
    }

    @Transactional(readOnly = true)
    public Page<Appointment> mine(CurrentUser who, AppointmentStatus status, Pageable pageable) {
        return appointments.findByPatient(who.id(), status, pageable);
    }

    /** Una cita ajena responde 404, no 403, para no confirmar que existe. */
    @Transactional(readOnly = true)
    public Appointment get(long id, CurrentUser who) {
        Appointment a = appointments.findDetailedById(id).orElseThrow(() -> new NotFoundException("Cita", id));
        if (!canSee(a, who)) {
            throw new NotFoundException("Cita", id);
        }
        return a;
    }

    @Transactional
    public Appointment cancel(long id, CurrentUser who) {
        Appointment a = get(id, who);
        requireBooked(a);
        Instant now = clock.instant();
        if (!now.isBefore(a.getStartsAt())) {
            throw new BusinessRuleException("cita-iniciada", "La cita ya empezó; no se puede cancelar");
        }
        boolean patientCancels = isPatient(a, who);
        if (patientCancels && now.plus(props.cancelNotice()).isAfter(a.getStartsAt())) {
            throw new BusinessRuleException("cancelacion-tardia", "Los pacientes pueden cancelar hasta "
                    + props.cancelNotice().toHours() + " horas antes; llama al consultorio");
        }
        a.markCancelled(now);
        return a;
    }

    @Transactional
    public Appointment recordAttendance(long id, AppointmentRequests.Outcome outcome, CurrentUser who) {
        Appointment a = get(id, who);
        if (!isProfessional(a, who) && !who.is(Role.ADMIN)) {
            throw new AccessDeniedException("Solo el profesional registra la asistencia");
        }
        requireBooked(a);
        if (clock.instant().isBefore(a.getStartsAt())) {
            throw new BusinessRuleException("cita-no-iniciada", "La asistencia se registra cuando la cita ya empezó");
        }
        a.markAttendance(outcome.toStatus());
        return a;
    }

    @Transactional(readOnly = true)
    public List<Appointment> agenda(long professionalId, LocalDate date, CurrentUser who) {
        Professional p = professionals.findById(professionalId)
                .orElseThrow(() -> new NotFoundException("Profesional", professionalId));
        boolean self = p.getUser() != null && p.getUser().getId() == who.id();
        if (!self && !who.is(Role.ADMIN)) {
            throw new AccessDeniedException("Solo puedes ver tu propia agenda");
        }
        Instant from = date.atStartOfDay(props.zone()).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(props.zone()).toInstant();
        return appointments.findAgenda(professionalId, from, to);
    }

    private static void requireBooked(Appointment a) {
        if (a.getStatus() != AppointmentStatus.BOOKED) {
            throw new ConflictException("cita-no-activa", "La cita está " + a.getStatus() + " y ya no se puede modificar");
        }
    }

    private static boolean canSee(Appointment a, CurrentUser who) {
        return who.is(Role.ADMIN) || isPatient(a, who) || isProfessional(a, who);
    }

    private static boolean isPatient(Appointment a, CurrentUser who) {
        return a.getPatient().getId() == who.id();
    }

    private static boolean isProfessional(Appointment a, CurrentUser who) {
        var account = a.getProfessional().getUser();
        return account != null && account.getId() == who.id();
    }

    private static String clean(String reason) {
        return reason == null || reason.isBlank() ? null : reason.strip();
    }
}
