package com.epam.erms.domain;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "audit_entry", indexes = @Index(columnList = "entityType,entityId"))
public class AuditEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, updatable = false, length = 50) public String entityType;
    @Column(nullable = false, updatable = false) public Long entityId;
    @Column(nullable = false, updatable = false, length = 50) public String action;
    @Column(nullable = false, updatable = false) public Long actorId;
    @Column(nullable = false, updatable = false, length = 20) public String actorRole;
    @Column(updatable = false, length = 4000) public String oldValue;
    @Column(updatable = false, length = 4000) public String newValue;
    @Column(name = "audit_comment", updatable = false, length = 2000) public String comment;
    @Column(name = "event_timestamp", nullable = false, updatable = false) public Instant timestamp;
}
