package io.github.hugodavidrs.turnos.support;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import io.github.hugodavidrs.turnos.auth.TokenService;
import io.github.hugodavidrs.turnos.professional.Professional;
import io.github.hugodavidrs.turnos.professional.ProfessionalRepository;
import io.github.hugodavidrs.turnos.professional.WorkingHours;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;
import io.github.hugodavidrs.turnos.user.UserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestComponent;

/** Crea datos de prueba con correos únicos para que las pruebas no dependan unas de otras. */
@TestComponent
public class Fixtures {

    private final UserRepository users;
    private final ProfessionalRepository professionals;
    /** Opcional: los tests de solo JPA (@DataJpaTest) no cargan la capa de seguridad. */
    private final ObjectProvider<TokenService> tokens;

    public Fixtures(UserRepository users, ProfessionalRepository professionals,
            ObjectProvider<TokenService> tokens) {
        this.users = users;
        this.professionals = professionals;
        this.tokens = tokens;
    }

    /** Encabezado Authorization listo para usar en MockMvc. */
    public String bearer(User user) {
        return "Bearer " + tokens.getObject().issue(user).accessToken();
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
        return professional(specialty, slotMinutes, LocalTime.of(9, 0), LocalTime.of(13, 0));
    }

    /** Profesional que atiende de lunes a viernes en el mismo bloque. */
    public Professional professional(String specialty, int slotMinutes, LocalTime from, LocalTime to) {
        Professional p = new Professional("Dra. Prueba", specialty, slotMinutes, user(Role.PROFESSIONAL));
        p.replaceWorkingHours(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY).stream()
                .map(day -> new WorkingHours(day, from, to))
                .toList());
        return professionals.save(p);
    }
}
