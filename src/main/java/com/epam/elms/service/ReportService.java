package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Balance;
import com.epam.elms.domain.LeaveRequest;
import com.epam.elms.domain.RequestStatus;
import com.epam.elms.repository.BalanceRepository;
import com.epam.elms.repository.EmployeeRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReportService {
    private final LeaveRequestService leaveRequests;
    private final BalanceRepository balances;
    private final EmployeeRepository employees;
    private final AccessService access;

    public record AbsenceEntry(Long employeeId, Long leaveTypeId, LocalDate startDate, LocalDate endDate) {
    }

    public ReportService(LeaveRequestService leaveRequests, BalanceRepository balances,
                         EmployeeRepository employees, AccessService access) {
        this.leaveRequests = leaveRequests;
        this.balances = balances;
        this.employees = employees;
        this.access = access;
    }

    public Page<LeaveRequest> leaveHistory(LeaveRequestService.Filter filter, Pageable pageable) {
        return leaveRequests.search(filter, access.visibleIds(false), pageable);
    }

    public Page<AbsenceEntry> teamAbsence(Long departmentId, LocalDate from, LocalDate to, Pageable pageable) {
        return leaveRequests.search(new LeaveRequestService.Filter(
                        null, departmentId, null, RequestStatus.APPROVED, from, to), access.visibleIds(false), pageable)
                .map(r -> new AbsenceEntry(r.employeeId, r.leaveTypeId, r.startDate, r.endDate));
    }

    public Page<Balance> balanceSummary(Long employeeId, Long departmentId, Long leaveTypeId, int year, Pageable pageable) {
        Set<Long> scope = access.visibleIds(false);
        if (employeeId != null && scope != null && !scope.contains(employeeId)) {
            throw ApiException.forbidden();
        }
        Set<Long> department = departmentId == null ? null
                : employees.findByDepartmentId(departmentId).stream().map(e -> e.id).collect(Collectors.toSet());
        return balances.findAll((root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(root.get("year"), year));
            for (Set<Long> ids : Arrays.asList(scope, department)) {
                if (ids != null) where.add(ids.isEmpty() ? cb.disjunction() : root.get("employeeId").in(ids));
            }
            if (employeeId != null) where.add(cb.equal(root.get("employeeId"), employeeId));
            if (leaveTypeId != null) where.add(cb.equal(root.get("leaveTypeId"), leaveTypeId));
            return cb.and(where.toArray(new Predicate[0]));
        }, pageable);
    }
}
