package io.github.hugodavidrs.turnos.availability;

import java.time.Instant;

/** Intervalo semiabierto {@code [start, end)}. */
public record TimeSlot(Instant start, Instant end) {

    public TimeSlot {
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start debe ser anterior a end");
        }
    }

    public boolean overlaps(TimeSlot other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
