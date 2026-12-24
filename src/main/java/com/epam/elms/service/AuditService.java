package com.epam.elms.service;

import com.epam.elms.common.CurrentUser;
import com.epam.elms.domain.AuditLog;
import com.epam.elms.repository.AuditLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class AuditService {
    private final AuditLogRepository repository;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AuditService(AuditLogRepository repository, ObjectMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** Serialises the current state, masking sensitive free text. */
    public String snapshot(Object value) {
        if (value == null) {
            return null;
        }
        JsonNode node = mapper.valueToTree(value);
        if (node instanceof ObjectNode object) {
            for (String field : List.of("reason", "approverComment")) {
                if (object.hasNonNull(field)) {
                    object.put(field, "***");
                }
            }
        }
        return node.toString();
    }

    /** Joins the business transaction: if this write fails the change rolls back. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String action, String entityType, Long entityId, String oldValue, Object newValue) {
        CurrentUser user = CurrentUser.get();
        AuditLog entry = new AuditLog();
        entry.actorId = user == null ? null : user.id();
        entry.actorType = user == null ? "SYSTEM" : user.role().name();
        entry.action = action;
        entry.entityType = entityType;
        entry.entityId = entityId;
        entry.oldValue = oldValue;
        entry.newValue = snapshot(newValue);
        entry.occurredAt = clock.instant();
        repository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(String entityType, Long entityId, Long actorId, LocalDate from, LocalDate to, Pageable pageable) {
        return repository.findAll((root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (entityType != null) where.add(cb.equal(root.get("entityType"), entityType));
            if (entityId != null) where.add(cb.equal(root.get("entityId"), entityId));
            if (actorId != null) where.add(cb.equal(root.get("actorId"), actorId));
            if (from != null) where.add(cb.greaterThanOrEqualTo(root.<Instant>get("occurredAt"), from.atStartOfDay(clock.getZone()).toInstant()));
            if (to != null) where.add(cb.lessThan(root.<Instant>get("occurredAt"), to.plusDays(1).atStartOfDay(clock.getZone()).toInstant()));
            return cb.and(where.toArray(new Predicate[0]));
        }, pageable);
    }
}
