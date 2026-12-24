package com.epam.elms.repository;

import com.epam.elms.domain.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long> {
    boolean existsByNameIgnoreCase(String name);
    List<LeaveType> findByActive(boolean active);
}
