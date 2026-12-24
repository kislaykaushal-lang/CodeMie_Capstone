package com.epam.elms.web;

import com.epam.elms.domain.Department;
import com.epam.elms.service.DepartmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final DepartmentService service;

    public record Body(@NotBlank @Size(max = 100) String name) {
    }

    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Department create(@Valid @RequestBody Body body) {
        return service.create(body.name());
    }

    @GetMapping("/{id}")
    public Department get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Department update(@PathVariable Long id, @Valid @RequestBody Body body) {
        return service.update(id, body.name());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return Map.of("message", "Deactivated");
    }

    @GetMapping
    public List<Department> list(@RequestParam(required = false) Boolean isActive) {
        return service.list(isActive);
    }
}
