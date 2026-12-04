package io.github.hugodavidrs.turnos.professional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.hugodavidrs.turnos.auth.AuthService;
import io.github.hugodavidrs.turnos.auth.CurrentUser;
import io.github.hugodavidrs.turnos.common.BusinessRuleException;
import io.github.hugodavidrs.turnos.common.NotFoundException;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfessionalService {

    private final ProfessionalRepository professionals;
    private final AuthService auth;

    ProfessionalService(ProfessionalRepository professionals, AuthService auth) {
        this.professionals = professionals;
        this.auth = auth;
    }

    @Transactional
    public Professional create(ProfessionalRequests.Create req) {
        User account = auth.createUser(req.email(), req.temporaryPassword(), req.fullName(), Role.PROFESSIONAL);
        Professional p = new Professional(req.fullName(), req.specialty(), req.slotMinutes(), account);
        if (req.workingHours() != null) {
            p.replaceWorkingHours(toEntities(req.workingHours()));
        }
        return professionals.save(p);
    }

    /** Un administrador puede editar cualquier horario; un profesional, solo el suyo. */
    @Transactional
    public Professional replaceHours(long id, List<ProfessionalRequests.Block> blocks, CurrentUser who) {
        Professional p = professionals.findWithHoursById(id)
                .orElseThrow(() -> new NotFoundException("Profesional", id));
        boolean owner = p.getUser() != null && p.getUser().getId() == who.id();
        if (!who.is(Role.ADMIN) && !owner) {
            throw new AccessDeniedException("Solo puedes editar tu propio horario");
        }
        List<WorkingHours> replacement = toEntities(blocks);
        // Hibernate ejecuta los INSERT antes que los DELETE; sin este flush intermedio el bloque
        // nuevo chocaría con el viejo en la restricción working_hours_no_overlap.
        p.replaceWorkingHours(List.of());
        professionals.flush();
        p.replaceWorkingHours(replacement);
        return professionals.saveAndFlush(p);
    }

    @Transactional
    public void deactivate(long id) {
        Professional p = professionals.findById(id).orElseThrow(() -> new NotFoundException("Profesional", id));
        p.setActive(false);
    }

    /**
     * Valida antes de tocar la base para devolver un error claro. La restricción
     * working_hours_no_overlap sigue siendo la última garantía.
     */
    static List<WorkingHours> toEntities(List<ProfessionalRequests.Block> blocks) {
        List<ProfessionalRequests.Block> sorted = new ArrayList<>(blocks);
        sorted.sort(Comparator.comparing(ProfessionalRequests.Block::day)
                .thenComparing(ProfessionalRequests.Block::start));
        for (int i = 0; i < sorted.size(); i++) {
            var b = sorted.get(i);
            if (!b.start().isBefore(b.end())) {
                throw new BusinessRuleException("horario-invalido",
                        "El bloque del " + b.day() + " debe terminar después de empezar (" + b.start() + "–" + b.end() + ")");
            }
            if (i > 0) {
                var prev = sorted.get(i - 1);
                if (prev.day() == b.day() && b.start().isBefore(prev.end())) {
                    throw new BusinessRuleException("horario-empalmado", "Los bloques del " + b.day() + " se empalman ("
                            + prev.start() + "–" + prev.end() + " y " + b.start() + "–" + b.end() + ")");
                }
            }
        }
        return sorted.stream().map(b -> new WorkingHours(b.day(), b.start(), b.end())).toList();
    }
}
