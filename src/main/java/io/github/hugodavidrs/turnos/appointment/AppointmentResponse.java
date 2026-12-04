package io.github.hugodavidrs.turnos.appointment;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public record AppointmentResponse(long id, Party professional, Party patient, OffsetDateTime start,
        OffsetDateTime end, AppointmentStatus status, String reason, Instant createdAt, Instant cancelledAt) {

    public record Party(long id, String fullName) {
    }

    static AppointmentResponse of(Appointment a, ZoneId zone) {
        return new AppointmentResponse(a.getId(),
                new Party(a.getProfessional().getId(), a.getProfessional().getFullName()),
                new Party(a.getPatient().getId(), a.getPatient().getFullName()),
                a.getStartsAt().atZone(zone).toOffsetDateTime(),
                a.getEndsAt().atZone(zone).toOffsetDateTime(),
                a.getStatus(), a.getReason(), a.getCreatedAt(), a.getCancelledAt());
    }
}
