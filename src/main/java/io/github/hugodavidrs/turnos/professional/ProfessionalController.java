package io.github.hugodavidrs.turnos.professional;

import java.time.LocalDate;

import io.github.hugodavidrs.turnos.availability.AvailabilityResponse;
import io.github.hugodavidrs.turnos.availability.AvailabilityService;
import io.github.hugodavidrs.turnos.common.NotFoundException;
import io.github.hugodavidrs.turnos.common.PageResponse;
import io.github.hugodavidrs.turnos.common.TurnosProperties;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/professionals")
class ProfessionalController {

    private final ProfessionalRepository professionals;
    private final AvailabilityService availability;
    private final TurnosProperties props;

    ProfessionalController(ProfessionalRepository professionals, AvailabilityService availability,
            TurnosProperties props) {
        this.professionals = professionals;
        this.availability = availability;
        this.props = props;
    }

    @GetMapping
    PageResponse<ProfessionalResponse> list(@RequestParam(required = false) String specialty,
            @PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC) Pageable pageable) {
        return PageResponse.of(professionals.search(specialty, pageable), ProfessionalResponse::summary);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    ProfessionalResponse get(@PathVariable long id) {
        return professionals.findWithHoursById(id)
                .filter(Professional::isActive)
                .map(ProfessionalResponse::detail)
                .orElseThrow(() -> new NotFoundException("Profesional", id));
    }

    @GetMapping("/{id}/availability")
    AvailabilityResponse availability(@PathVariable long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return AvailabilityResponse.of(id, date, props.zone(), availability.freeSlots(id, date));
    }
}
