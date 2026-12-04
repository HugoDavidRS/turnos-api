package io.github.hugodavidrs.turnos.availability;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import io.github.hugodavidrs.turnos.appointment.AppointmentRepository;
import io.github.hugodavidrs.turnos.common.BusinessRuleException;
import io.github.hugodavidrs.turnos.common.NotFoundException;
import io.github.hugodavidrs.turnos.common.TurnosProperties;
import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.professional.ProfessionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {

    private final ProfessionalRepository professionals;
    private final AppointmentRepository appointments;
    private final TurnosProperties props;
    private final Clock clock;

    AvailabilityService(ProfessionalRepository professionals, AppointmentRepository appointments,
            TurnosProperties props, Clock clock) {
        this.professionals = professionals;
        this.appointments = appointments;
        this.props = props;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TimeSlot> freeSlots(long professionalId, LocalDate date) {
        Professional professional = professionals.findWithHoursById(professionalId)
                .filter(Professional::isActive)
                .orElseThrow(() -> new NotFoundException("Profesional", professionalId));
        return freeSlots(professional, date);
    }

    /** Versión que reutiliza un profesional ya cargado (la usa también la reserva). */
    @Transactional(readOnly = true)
    public List<TimeSlot> freeSlots(Professional professional, LocalDate date) {
        checkDateInRange(date);
        var blocks = professional.hoursOn(date.getDayOfWeek()).stream()
                .map(h -> new SlotCalculator.Block(h.getStartTime(), h.getEndTime()))
                .toList();
        if (blocks.isEmpty()) {
            return List.of();
        }
        Instant dayStart = date.atStartOfDay(props.zone()).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(props.zone()).toInstant();
        var busy = appointments.findActiveOverlapping(professional.getId(), dayStart, dayEnd).stream()
                .map(a -> new TimeSlot(a.getStartsAt(), a.getEndsAt()))
                .toList();
        Instant earliest = clock.instant().plus(props.minNotice());
        return SlotCalculator.freeSlots(date, props.zone(), blocks, professional.getSlotDuration(), busy,
                earliest);
    }

    /**
     * Todos los huecos que el horario permite ese día, ocupados o no. Sirve para distinguir
     * "ese horario ya lo tomó alguien" (409) de "ese horario no existe" (422).
     */
    public List<TimeSlot> scheduledSlots(Professional professional, LocalDate date) {
        var blocks = professional.hoursOn(date.getDayOfWeek()).stream()
                .map(h -> new SlotCalculator.Block(h.getStartTime(), h.getEndTime()))
                .toList();
        return SlotCalculator.freeSlots(date, props.zone(), blocks, professional.getSlotDuration(), List.of(),
                Instant.MIN);
    }

    private void checkDateInRange(LocalDate date) {
        LocalDate today = LocalDate.now(clock.withZone(props.zone()));
        if (date.isBefore(today)) {
            throw new BusinessRuleException("fecha-pasada", "La fecha " + date + " ya pasó");
        }
        if (date.isAfter(today.plusDays(props.maxDaysAhead()))) {
            throw new BusinessRuleException("fecha-lejana",
                    "Solo se puede agendar hasta " + props.maxDaysAhead() + " días adelante");
        }
    }
}
