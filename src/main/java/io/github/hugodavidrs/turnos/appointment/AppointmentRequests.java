package io.github.hugodavidrs.turnos.appointment;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AppointmentRequests {

    private AppointmentRequests() {
    }

    /**
     * @param start inicio del hueco tal como lo devuelve /availability, con desfase
     *              (p. ej. 2026-12-08T09:30:00-06:00)
     */
    public record Book(@NotNull Long professionalId, @NotNull OffsetDateTime start,
            @Size(max = 500) String reason) {
    }

    public record Attendance(@NotNull Outcome outcome) {
    }

    public enum Outcome {
        COMPLETED, NO_SHOW;

        AppointmentStatus toStatus() {
            return AppointmentStatus.valueOf(name());
        }
    }
}
