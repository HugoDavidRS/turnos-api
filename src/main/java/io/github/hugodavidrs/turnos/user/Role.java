package io.github.hugodavidrs.turnos.user;

public enum Role {
    /** Agenda y cancela sus propias citas. */
    PATIENT,
    /** Consulta su agenda y marca asistencia. */
    PROFESSIONAL,
    /** Da de alta profesionales y sus horarios. */
    ADMIN
}
