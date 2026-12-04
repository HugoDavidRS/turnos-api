package io.github.hugodavidrs.turnos.availability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import io.github.hugodavidrs.turnos.availability.SlotCalculator.Block;
import org.junit.jupiter.api.Test;

class SlotCalculatorTest {

    static final ZoneId MX = ZoneId.of("America/Mexico_City");
    static final LocalDate DAY = LocalDate.of(2026, 12, 8);
    static final Duration HALF_HOUR = Duration.ofMinutes(30);
    static final Instant LONG_AGO = Instant.EPOCH;

    static Instant at(int h, int m) {
        return ZonedDateTime.of(DAY, LocalTime.of(h, m), MX).toInstant();
    }

    static Block block(int fromH, int fromM, int toH, int toM) {
        return new Block(LocalTime.of(fromH, fromM), LocalTime.of(toH, toM));
    }

    static List<LocalTime> starts(List<TimeSlot> slots) {
        return slots.stream().map(s -> s.start().atZone(MX).toLocalTime()).toList();
    }

    @Test
    void cortaElBloqueEnHuecosConsecutivos() {
        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 11, 0)), HALF_HOUR, List.of(), LONG_AGO);

        assertThat(starts(slots)).containsExactly(
                LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30));
        assertThat(slots.getLast().end()).isEqualTo(at(11, 0));
    }

    @Test
    void descartaElSobranteQueNoAlcanzaUnHueco() {
        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 10, 40)), HALF_HOUR, List.of(), LONG_AGO);

        assertThat(starts(slots)).containsExactly(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0));
    }

    @Test
    void unBloqueMasCortoQueElHuecoNoOfreceNada() {
        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 9, 20)), HALF_HOUR, List.of(), LONG_AGO);

        assertThat(slots).isEmpty();
    }

    @Test
    void respetaVariosBloquesEnElMismoDia() {
        var slots = SlotCalculator.freeSlots(DAY, MX,
                List.of(block(9, 0, 10, 0), block(16, 0, 17, 0)), HALF_HOUR, List.of(), LONG_AGO);

        assertThat(starts(slots)).containsExactly(
                LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(16, 0), LocalTime.of(16, 30));
    }

    @Test
    void quitaLosHuecosOcupados() {
        var busy = List.of(new TimeSlot(at(9, 30), at(10, 0)));

        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 11, 0)), HALF_HOUR, busy, LONG_AGO);

        assertThat(starts(slots)).containsExactly(LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(10, 30));
    }

    @Test
    void unaCitaDesalineadaBloqueaTodosLosHuecosQueToca() {
        // Una cita de 9:45 a 10:15 (p. ej. de cuando el profesional usaba otra duración)
        var busy = List.of(new TimeSlot(at(9, 45), at(10, 15)));

        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 11, 0)), HALF_HOUR, busy, LONG_AGO);

        assertThat(starts(slots)).containsExactly(LocalTime.of(9, 0), LocalTime.of(10, 30));
    }

    @Test
    void lasCitasContiguasNoSeConsideranEmpalmadas() {
        var busy = List.of(new TimeSlot(at(8, 30), at(9, 0)), new TimeSlot(at(10, 0), at(10, 30)));

        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 10, 0)), HALF_HOUR, busy, LONG_AGO);

        assertThat(starts(slots)).containsExactly(LocalTime.of(9, 0), LocalTime.of(9, 30));
    }

    @Test
    void noOfreceHuecosAntesDeLaAnticipacionMinima() {
        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 11, 0)), HALF_HOUR, List.of(),
                at(9, 50));

        assertThat(starts(slots)).containsExactly(LocalTime.of(10, 0), LocalTime.of(10, 30));
    }

    @Test
    void elHuecoQueEmpiezaJustoEnElLimiteSiSeOfrece() {
        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 10, 0)), HALF_HOUR, List.of(),
                at(9, 30));

        assertThat(starts(slots)).containsExactly(LocalTime.of(9, 30));
    }

    @Test
    void convierteLaHoraLocalAInstanteConLaZona() {
        var slots = SlotCalculator.freeSlots(DAY, MX, List.of(block(9, 0, 9, 30)), HALF_HOUR, List.of(), LONG_AGO);

        // Ciudad de México es UTC-6 todo el año desde 2022.
        assertThat(slots.getFirst().start()).isEqualTo(Instant.parse("2026-12-08T15:00:00Z"));
    }

    @Test
    void elCambioAHorarioDeVeranoNoInventaHuecos() {
        // En Nueva York el 8 de marzo de 2026 el reloj salta de 02:00 a 03:00.
        ZoneId ny = ZoneId.of("America/New_York");
        LocalDate dstDay = LocalDate.of(2026, 3, 8);

        var slots = SlotCalculator.freeSlots(dstDay, ny, List.of(new Block(LocalTime.of(1, 0), LocalTime.of(4, 0))),
                HALF_HOUR, List.of(), LONG_AGO);

        // De 01:00 a 04:00 locales solo hay 2 horas reales: 4 huecos, no 6.
        assertThat(slots).hasSize(4);
        assertThat(Duration.between(slots.getFirst().start(), slots.getLast().end())).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void rechazaUnaDuracionNoPositiva() {
        assertThatIllegalArgumentException().isThrownBy(() -> SlotCalculator.freeSlots(DAY, MX,
                List.of(block(9, 0, 10, 0)), Duration.ZERO, List.of(), LONG_AGO));
    }

    @Test
    void sinHorarioNoHayHuecos() {
        assertThat(SlotCalculator.freeSlots(DAY, MX, List.of(), HALF_HOUR, List.of(), LONG_AGO)).isEmpty();
    }
}
