package io.github.hugodavidrs.turnos.professional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ProfessionalRequests {

    private ProfessionalRequests() {
    }

    /** Alta de un profesional junto con la cuenta con la que iniciará sesión. */
    public record Create(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 80) String specialty,
            @Min(10) @Max(240) int slotMinutes,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String temporaryPassword,
            @Valid @Size(max = 50) List<Block> workingHours) {
    }

    public record Block(@NotNull DayOfWeek day, @NotNull LocalTime start, @NotNull LocalTime end) {
    }

    public record ReplaceHours(@NotNull @Valid @Size(max = 50) List<Block> workingHours) {
    }
}
