package io.github.hugodavidrs.turnos.professional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record ProfessionalResponse(long id, String fullName, String specialty, int slotMinutes,
        List<Block> workingHours) {

    public record Block(DayOfWeek day, LocalTime start, LocalTime end) {
    }

    /** Resumen para listados (sin horario, evita cargar la colección). */
    static ProfessionalResponse summary(Professional p) {
        return new ProfessionalResponse(p.getId(), p.getFullName(), p.getSpecialty(),
                (int) p.getSlotDuration().toMinutes(), null);
    }

    static ProfessionalResponse detail(Professional p) {
        return new ProfessionalResponse(p.getId(), p.getFullName(), p.getSpecialty(),
                (int) p.getSlotDuration().toMinutes(), p.getWorkingHours().stream()
                        .map(h -> new Block(h.getDayOfWeek(), h.getStartTime(), h.getEndTime()))
                        .toList());
    }
}
