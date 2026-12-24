package com.epam.elms.repository;

import com.epam.elms.domain.LeaveRequest;
import com.epam.elms.domain.RequestStatus;
import org.springframework.data.jpa.repository.*;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long>, JpaSpecificationExecutor<LeaveRequest> {
    /** Overlap: existing.start <= newEnd and existing.end >= newStart. */
    boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId, Collection<RequestStatus> statuses, LocalDate newEnd, LocalDate newStart);

    List<LeaveRequest> findByEmployeeIdAndStatus(Long employeeId, RequestStatus status);

    @Query("select r.employeeId from LeaveRequest r where r.id = :id")
    Optional<Long> findEmployeeIdById(Long id);
}
