package io.github.hugodavidrs.turnos.appointment;

public enum AppointmentStatus {
    /** Reservada y vigente: ocupa el horario. */
    BOOKED,
    /** Cancelada: libera el horario. */
    CANCELLED,
    /** El paciente asistió. */
    COMPLETED,
    /** El paciente no se presentó. */
    NO_SHOW
}
