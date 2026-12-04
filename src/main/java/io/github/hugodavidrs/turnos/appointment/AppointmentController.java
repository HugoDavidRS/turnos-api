package io.github.hugodavidrs.turnos.appointment;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import io.github.hugodavidrs.turnos.auth.CurrentUser;
import io.github.hugodavidrs.turnos.common.PageResponse;
import io.github.hugodavidrs.turnos.common.TurnosProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Citas", description = "Reservar, consultar, cancelar y registrar asistencia")
class AppointmentController {

    private final AppointmentService service;
    private final TurnosProperties props;

    AppointmentController(AppointmentService service, TurnosProperties props) {
        this.service = service;
        this.props = props;
    }

    @Operation(summary = "Reservar un hueco (PATIENT)")
    @ApiResponse(responseCode = "201", description = "Cita reservada")
    @ApiResponse(responseCode = "409", description = "horario-ocupado o paciente-ocupado",
            content = @Content(mediaType = "application/problem+json"))
    @ApiResponse(responseCode = "422", description = "hueco-invalido o anticipacion-insuficiente",
            content = @Content(mediaType = "application/problem+json"))
    @PostMapping("/api/v1/appointments")
    @PreAuthorize("hasRole('PATIENT')")
    ResponseEntity<AppointmentResponse> book(@Valid @RequestBody AppointmentRequests.Book req,
            @AuthenticationPrincipal Jwt jwt) {
        Appointment a = service.book(req, CurrentUser.from(jwt));
        return ResponseEntity.created(URI.create("/api/v1/appointments/" + a.getId())).body(view(a));
    }

    @Operation(summary = "Mis citas")
    @GetMapping("/api/v1/appointments/mine")
    PageResponse<AppointmentResponse> mine(@RequestParam(required = false) AppointmentStatus status,
            @PageableDefault(size = 20, sort = "startsAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return PageResponse.of(service.mine(CurrentUser.from(jwt), status, pageable), this::view);
    }

    @Operation(summary = "Ver una cita")
    @GetMapping("/api/v1/appointments/{id}")
    AppointmentResponse get(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return view(service.get(id, CurrentUser.from(jwt)));
    }

    @Operation(summary = "Cancelar una cita")
    @PostMapping("/api/v1/appointments/{id}/cancel")
    AppointmentResponse cancel(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return view(service.cancel(id, CurrentUser.from(jwt)));
    }

    @Operation(summary = "Registrar asistencia (PROFESSIONAL o ADMIN)")
    @PostMapping("/api/v1/appointments/{id}/attendance")
    @PreAuthorize("hasAnyRole('PROFESSIONAL', 'ADMIN')")
    AppointmentResponse attendance(@PathVariable long id, @Valid @RequestBody AppointmentRequests.Attendance req,
            @AuthenticationPrincipal Jwt jwt) {
        return view(service.recordAttendance(id, req.outcome(), CurrentUser.from(jwt)));
    }

    @Operation(summary = "Agenda del día de un profesional")
    @GetMapping("/api/v1/professionals/{id}/agenda")
    @PreAuthorize("hasAnyRole('PROFESSIONAL', 'ADMIN')")
    List<AppointmentResponse> agenda(@PathVariable long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal Jwt jwt) {
        return service.agenda(id, date, CurrentUser.from(jwt)).stream().map(this::view).toList();
    }

    private AppointmentResponse view(Appointment a) {
        return AppointmentResponse.of(a, props.zone());
    }
}
