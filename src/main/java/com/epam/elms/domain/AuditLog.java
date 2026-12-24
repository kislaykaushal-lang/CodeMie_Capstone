package com.epam.elms.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import java.time.Instant;

@Entity
@Immutable
@Table(name = "audit_log")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long actorId;
    public String actorType;
    public String action;
    public String entityType;
    public Long entityId;
    @Column(length = 4000)
    public String oldValue;
    @Column(length = 4000)
    public String newValue;
    public Instant occurredAt;
}
