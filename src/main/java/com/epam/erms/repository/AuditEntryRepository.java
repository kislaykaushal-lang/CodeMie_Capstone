package com.epam.erms.repository;

import com.epam.erms.domain.AuditEntry;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

/** Append and read only: no update or delete operations are exposed. */
public interface AuditEntryRepository extends Repository<AuditEntry, Long> {
    AuditEntry save(AuditEntry entry);

    List<AuditEntry> findByEntityTypeAndEntityIdOrderByIdAsc(String entityType, Long entityId);

    Page<AuditEntry> findAll(Pageable pageable);
}
