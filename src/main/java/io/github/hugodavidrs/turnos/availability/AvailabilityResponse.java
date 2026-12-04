package io.github.hugodavidrs.turnos.availability;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

/** Huecos libres de un día, con horas expresadas en la zona del consultorio. */
public record AvailabilityResponse(long professionalId, LocalDate date, String zone, List<Slot> slots) {

    public record Slot(OffsetDateTime start, OffsetDateTime end) {
    }

    public static AvailabilityResponse of(long professionalId, LocalDate date, ZoneId zone,
            List<TimeSlot> slots) {
        return new AvailabilityResponse(professionalId, date, zone.getId(), slots.stream()
                .map(s -> new Slot(s.start().atZone(zone).toOffsetDateTime(),
                        s.end().atZone(zone).toOffsetDateTime()))
                .toList());
    }
}
