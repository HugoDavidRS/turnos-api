package io.github.hugodavidrs.turnos.support;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.professional.ProfessionalRepository;
import io.github.hugodavidrs.turnos.professional.WorkingHours;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;
import io.github.hugodavidrs.turnos.user.UserRepository;
import org.springframework.boot.test.context.TestComponent;

/** Crea datos de prueba con correos únicos para que las pruebas no dependan unas de otras. */
@TestComponent
public class Fixtures {

    private final UserRepository users;
    private final ProfessionalRepository professionals;

    public Fixtures(UserRepository users, ProfessionalRepository professionals) {
        this.users = users;
        this.professionals = professionals;
    }

    public User user(Role role) {
        String email = role.name().toLowerCase() + "-" + UUID.randomUUID() + "@prueba.com";
        return users.save(new User(email, "{noop}x", "Usuario de prueba", role));
    }

    /** Profesional de nutrición con huecos de 30 min, lunes a viernes de 09:00 a 13:00. */
    public Professional professional() {
        return professional("Nutrición", 30);
    }

    public Professional professional(String specialty, int slotMinutes) {
        Professional p = new Professional("Dra. Prueba", specialty, slotMinutes, user(Role.PROFESSIONAL));
        p.replaceWorkingHours(List.of(
                new WorkingHours(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new WorkingHours(DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new WorkingHours(DayOfWeek.WEDNESDAY, LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new WorkingHours(DayOfWeek.THURSDAY, LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new WorkingHours(DayOfWeek.FRIDAY, LocalTime.of(9, 0), LocalTime.of(13, 0))));
        return professionals.save(p);
    }
}
