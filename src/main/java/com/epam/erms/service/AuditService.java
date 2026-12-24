package com.epam.erms.service;

import com.epam.erms.domain.AuditEntry;
import com.epam.erms.domain.Role;
import com.epam.erms.repository.AuditEntryRepository;
import com.epam.erms.security.CurrentUser;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditEntryRepository entries;
    private final Clock clock;

    public AuditService(AuditEntryRepository entries, Clock clock) {
        this.entries = entries;
        this.clock = clock;
    }

    /** Must join the caller's transaction so an audit failure rolls back the action. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(CurrentUser actor, Role actingAs, String entityType, Long entityId, String action,
            String oldValue, String newValue, String comment) {
        AuditEntry e = new AuditEntry();
        e.actorId = actor.id();
        e.actorRole = actingAs.name();
        e.entityType = entityType;
        e.entityId = entityId;
        e.action = action;
        e.oldValue = oldValue;
        e.newValue = newValue;
        e.comment = comment;
        e.timestamp = clock.instant();
        entries.save(e);
    }
}
