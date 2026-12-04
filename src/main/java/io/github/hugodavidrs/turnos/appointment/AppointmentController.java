package io.github.hugodavidrs.turnos.appointment;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import io.github.hugodavidrs.turnos.auth.CurrentUser;
import io.github.hugodavidrs.turnos.common.PageResponse;
import io.github.hugodavidrs.turnos.common.TurnosProperties;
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
class AppointmentController {

    private final AppointmentService service;
    private final TurnosProperties props;

    AppointmentController(AppointmentService service, TurnosProperties props) {
        this.service = service;
        this.props = props;
    }

    @PostMapping("/api/v1/appointments")
    @PreAuthorize("hasRole('PATIENT')")
    ResponseEntity<AppointmentResponse> book(@Valid @RequestBody AppointmentRequests.Book req,
            @AuthenticationPrincipal Jwt jwt) {
        Appointment a = service.book(req, CurrentUser.from(jwt));
        return ResponseEntity.created(URI.create("/api/v1/appointments/" + a.getId())).body(view(a));
    }

    @GetMapping("/api/v1/appointments/mine")
    PageResponse<AppointmentResponse> mine(@RequestParam(required = false) AppointmentStatus status,
            @PageableDefault(size = 20, sort = "startsAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return PageResponse.of(service.mine(CurrentUser.from(jwt), status, pageable), this::view);
    }

    @GetMapping("/api/v1/appointments/{id}")
    AppointmentResponse get(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return view(service.get(id, CurrentUser.from(jwt)));
    }

    @PostMapping("/api/v1/appointments/{id}/cancel")
    AppointmentResponse cancel(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return view(service.cancel(id, CurrentUser.from(jwt)));
    }

    @PostMapping("/api/v1/appointments/{id}/attendance")
    @PreAuthorize("hasAnyRole('PROFESSIONAL', 'ADMIN')")
    AppointmentResponse attendance(@PathVariable long id, @Valid @RequestBody AppointmentRequests.Attendance req,
            @AuthenticationPrincipal Jwt jwt) {
        return view(service.recordAttendance(id, req.outcome(), CurrentUser.from(jwt)));
    }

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
