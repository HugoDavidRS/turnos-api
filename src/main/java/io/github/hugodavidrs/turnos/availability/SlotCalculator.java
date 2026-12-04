package io.github.hugodavidrs.turnos.availability;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Calcula los huecos libres de un día. Es una función pura (sin base de datos ni reloj global)
 * para poder probar cada regla de forma aislada.
 *
 * <p>Reglas:
 * <ul>
 *   <li>Los bloques del horario se cortan en huecos consecutivos de {@code slot} minutos; el
 *       sobrante al final de un bloque se descarta (no se ofrecen citas que se salgan del horario).</li>
 *   <li>Las horas locales se convierten a instantes con la zona del consultorio, así un cambio
 *       de horario de verano no produce huecos inexistentes ni duplicados.</li>
 *   <li>Se quitan los huecos que se cruzan con una cita ocupada y los que empiezan antes de
 *       {@code earliestStart} (ahora + anticipación mínima).</li>
 * </ul>
 */
public final class SlotCalculator {

    private SlotCalculator() {
    }

    /** Un bloque de horario en hora local. */
    public record Block(LocalTime start, LocalTime end) {
    }

    public static List<TimeSlot> freeSlots(LocalDate date, ZoneId zone, List<Block> blocks, Duration slot,
            List<TimeSlot> busy, Instant earliestStart) {
        if (slot.isZero() || slot.isNegative()) {
            throw new IllegalArgumentException("La duración del hueco debe ser positiva");
        }
        List<TimeSlot> result = new ArrayList<>();
        for (Block block : blocks) {
            Instant blockEnd = ZonedDateTime.of(date, block.end(), zone).toInstant();
            Instant cursor = ZonedDateTime.of(date, block.start(), zone).toInstant();
            while (!cursor.plus(slot).isAfter(blockEnd)) {
                TimeSlot candidate = new TimeSlot(cursor, cursor.plus(slot));
                if (!candidate.start().isBefore(earliestStart)
                        && busy.stream().noneMatch(candidate::overlaps)) {
                    result.add(candidate);
                }
                cursor = cursor.plus(slot);
            }
        }
        return result;
    }
}
