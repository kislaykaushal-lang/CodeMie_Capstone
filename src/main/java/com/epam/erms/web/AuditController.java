package com.epam.erms.web;

import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.AuditEntry;
import com.epam.erms.domain.Role;
import com.epam.erms.repository.AuditEntryRepository;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.ClaimAccess;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuditController {
    private final AuditEntryRepository entries;
    private final ClaimAccess access;

    public AuditController(AuditEntryRepository entries, ClaimAccess access) {
        this.entries = entries;
        this.access = access;
    }

    @GetMapping("/claims/{id}/history")
    public List<AuditEntry> history(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        if (!me.has(Role.ADMIN)) {
            access.viewable(me, id);
        }
        return entries.findByEntityTypeAndEntityIdOrderByIdAsc("CLAIM", id);
    }

    @GetMapping("/audit")
    public PageResponse<AuditEntry> all(@AuthenticationPrincipal CurrentUser me,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        me.require(Role.AUDITOR, Role.ADMIN);
        return PageResponse.of(entries.findAll(PageResponse.request(page, size)), e -> e);
    }
}
