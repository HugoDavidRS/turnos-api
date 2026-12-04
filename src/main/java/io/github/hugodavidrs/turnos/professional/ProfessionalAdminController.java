package io.github.hugodavidrs.turnos.professional;

import java.net.URI;

import io.github.hugodavidrs.turnos.auth.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Operaciones que modifican profesionales; requieren token. */
@RestController
@Tag(name = "Administración", description = "Alta de profesionales y horarios (requiere token)")
@RequestMapping("/api/v1/professionals")
class ProfessionalAdminController {

    private final ProfessionalService service;

    ProfessionalAdminController(ProfessionalService service) {
        this.service = service;
    }

    @Operation(summary = "Dar de alta un profesional con su cuenta (ADMIN)")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<ProfessionalResponse> create(@Valid @RequestBody ProfessionalRequests.Create req) {
        Professional p = service.create(req);
        return ResponseEntity.created(URI.create("/api/v1/professionals/" + p.getId()))
                .body(ProfessionalResponse.detail(p));
    }

    @Operation(summary = "Reemplazar el horario semanal (ADMIN o el propio profesional)")
    @PutMapping("/{id}/working-hours")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROFESSIONAL')")
    ProfessionalResponse replaceHours(@PathVariable long id, @Valid @RequestBody ProfessionalRequests.ReplaceHours req,
            @AuthenticationPrincipal Jwt jwt) {
        return ProfessionalResponse.detail(service.replaceHours(id, req.workingHours(), CurrentUser.from(jwt)));
    }

    @Operation(summary = "Desactivar un profesional (ADMIN)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@PathVariable long id) {
        service.deactivate(id);
    }
}
