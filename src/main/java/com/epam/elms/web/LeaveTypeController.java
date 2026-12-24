package com.epam.elms.web;

import com.epam.elms.common.LeaveTypeRequest;
import com.epam.elms.domain.LeaveType;
import com.epam.elms.service.LeaveTypeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leave-types")
public class LeaveTypeController {
    private final LeaveTypeService service;

    public LeaveTypeController(LeaveTypeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('HR_ADMIN')")
    public LeaveType create(@Valid @RequestBody LeaveTypeRequest body) {
        return service.create(body);
    }

    @GetMapping("/{id}")
    public LeaveType get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public LeaveType update(@PathVariable Long id, @Valid @RequestBody LeaveTypeRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public Map<String, String> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return Map.of("message", "Deactivated");
    }

    @GetMapping
    public List<LeaveType> list(@RequestParam(required = false) Boolean isActive) {
        return service.list(isActive);
    }
}
