package com.epam.elms.web;

import com.epam.elms.common.Pages;
import com.epam.elms.domain.AuditLog;
import com.epam.elms.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/audit-logs")
@PreAuthorize("hasRole('HR_ADMIN')")
public class AuditController {
    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    @GetMapping
    public Page<AuditLog> search(@RequestParam(required = false) String entityType,
                                 @RequestParam(required = false) Long entityId,
                                 @RequestParam(required = false) Long actorId,
                                 @RequestParam(required = false) LocalDate startDate,
                                 @RequestParam(required = false) LocalDate endDate,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return service.search(entityType, entityId, actorId, startDate, endDate, Pages.of(page, size));
    }
}
