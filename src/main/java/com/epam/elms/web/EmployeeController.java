package com.epam.elms.web;

import com.epam.elms.common.Pages;
import com.epam.elms.domain.Employee;
import com.epam.elms.service.AccessService;
import com.epam.elms.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService service;
    private final AccessService access;

    public EmployeeController(EmployeeService service, AccessService access) {
        this.service = service;
        this.access = access;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Employee create(@Valid @RequestBody EmployeeService.EmployeeRequest body) {
        return service.create(body);
    }

    @GetMapping("/{id}")
    public Employee get(@PathVariable Long id) {
        access.requireRead(id);
        return service.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Employee update(@PathVariable Long id, @Valid @RequestBody EmployeeService.EmployeeRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return Map.of("message", "Deactivated");
    }

    @GetMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Page<Employee> list(@RequestParam(required = false) Long departmentId,
                               @RequestParam(required = false) Boolean isActive,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size) {
        return service.list(departmentId, isActive, Pages.of(page, size));
    }

    @GetMapping("/{id}/direct-reports")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public List<Employee> directReports(@PathVariable Long id) {
        if (!access.user().id().equals(id) && access.visibleIds(false) != null) {
            throw com.epam.elms.common.ApiException.forbidden();
        }
        return service.directReports(id);
    }
}
