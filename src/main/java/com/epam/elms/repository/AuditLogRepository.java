package com.epam.elms.repository;

import com.epam.elms.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.Repository;

/** Deliberately exposes no update or delete operations. */
public interface AuditLogRepository extends Repository<AuditLog, Long> {
    AuditLog save(AuditLog entry);
    Page<AuditLog> findAll(Specification<AuditLog> spec, Pageable pageable);
}
