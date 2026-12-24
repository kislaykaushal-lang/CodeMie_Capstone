package com.epam.elms.web;

import com.epam.elms.domain.Holiday;
import com.epam.elms.service.HolidayService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/holidays")
public class HolidayController {
    private final HolidayService service;

    public record Body(LocalDate date, @NotBlank @Size(max = 100) String name) {
    }

    public HolidayController(HolidayService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Holiday create(@Valid @RequestBody Body body) {
        if (body.date() == null) {
            throw com.epam.elms.common.ApiException.badRequest("INVALID_REQUEST", "Invalid fields: date");
        }
        return service.create(body.date(), body.name());
    }

    @GetMapping("/{id}")
    public Holiday get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Holiday update(@PathVariable Long id, @Valid @RequestBody Body body) {
        return service.update(id, body.date(), body.name());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        service.delete(id);
        return Map.of("message", "Deleted");
    }

    @GetMapping
    public List<Holiday> list(@RequestParam(required = false) Integer year) {
        return service.list(year);
    }
}
