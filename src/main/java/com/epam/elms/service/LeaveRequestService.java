package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.CurrentUser;
import com.epam.elms.domain.*;
import com.epam.elms.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class LeaveRequestService {
    private static final List<RequestStatus> BLOCKING = List.of(RequestStatus.PENDING, RequestStatus.APPROVED);

    private final LeaveRequestRepository requests;
    private final EmployeeRepository employees;
    private final LeaveTypeRepository leaveTypes;
    private final HolidayRepository holidays;
    private final BalanceService balances;
    private final AccessService access;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public record Filter(Long employeeId, Long departmentId, Long leaveTypeId, RequestStatus status,
                         LocalDate startDate, LocalDate endDate) {
    }

    public LeaveRequestService(LeaveRequestRepository requests, EmployeeRepository employees,
                               LeaveTypeRepository leaveTypes, HolidayRepository holidays, BalanceService balances,
                               AccessService access, AuditService audit, ApplicationEventPublisher events, Clock clock) {
        this.requests = requests;
        this.employees = employees;
        this.leaveTypes = leaveTypes;
        this.holidays = holidays;
        this.balances = balances;
        this.access = access;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    public LeaveRequest submit(Long leaveTypeId, LocalDate start, LocalDate end, String reason) {
        Employee employee = lock(access.user().id());
        if (!employee.active) {
            throw ApiException.forbidden();
        }
        LeaveType type = leaveTypes.findById(leaveTypeId).orElseThrow(() -> ApiException.notFound("Leave type"));
        if (!type.active) {
            throw ApiException.badRequest("LEAVE_TYPE_INACTIVE", "Leave type is inactive");
        }
        if (end.isBefore(start)) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "End date is before start date");
        }
        if (start.getYear() != end.getYear()) {
            throw ApiException.badRequest("SPANS_TWO_YEARS", "Submit a separate request for each leave year");
        }
        if (start.isBefore(employee.joiningDate)) {
            throw ApiException.badRequest("START_BEFORE_JOINING", "Start date is before joining date");
        }
        LocalDate today = LocalDate.now(clock);
        if (start.isBefore(today)) {
            if (ChronoUnit.DAYS.between(start, today) > type.backdatingWindowDays) {
                throw ApiException.badRequest("BACKDATING_EXCEEDED", "Start date is outside the backdating window");
            }
        } else if (ChronoUnit.DAYS.between(today, start) < type.minNoticeDays) {
            throw ApiException.badRequest("INSUFFICIENT_NOTICE", "Minimum notice period is not met");
        }
        int days = chargeableDays(start, end);
        if (days == 0) {
            throw ApiException.badRequest("NO_CHARGEABLE_DAYS", "The range contains no working days");
        }
        if (requests.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                employee.id, BLOCKING, end, start)) {
            throw ApiException.conflict("OVERLAP_DETECTED", "Dates overlap an existing request");
        }
        if (type.maxConsecutiveDays != null && days > type.maxConsecutiveDays) {
            throw ApiException.badRequest("MAX_CONSECUTIVE_EXCEEDED", "Maximum consecutive days exceeded");
        }
        if (type.balanceControlled) {
            balances.reserve(employee.id, type.id, start.getYear(), BigDecimal.valueOf(days));
        }
        LeaveRequest request = new LeaveRequest();
        request.employeeId = employee.id;
        request.leaveTypeId = type.id;
        request.startDate = start;
        request.endDate = end;
        request.chargeableDays = days;
        request.reason = reason;
        request.status = RequestStatus.PENDING;
        request.balanceReserved = type.balanceControlled;
        requests.save(request);
        audit.record("SUBMIT_LEAVE_REQUEST", "LeaveRequest", request.id, null, request);
        events.publishEvent(new LeaveEvent(request.id, employee.id, "REQUEST_SUBMITTED", false, true));
        return request;
    }

    public LeaveRequest approve(Long id, String comment) {
        return decide(id, RequestStatus.APPROVED, comment);
    }

    public LeaveRequest reject(Long id, String comment) {
        if (comment == null || comment.isBlank()) {
            throw ApiException.badRequest("COMMENT_REQUIRED", "Rejection requires a comment");
        }
        return decide(id, RequestStatus.REJECTED, comment);
    }

    private LeaveRequest decide(Long id, RequestStatus decision, String comment) {
        CurrentUser actor = access.user();
        Employee owner = lockOwner(id);
        LeaveRequest request = find(id);
        if (owner.id.equals(actor.id())) {
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "SELF_APPROVAL_NOT_ALLOWED", "You cannot decide your own request");
        }
        boolean assignedManager = actor.role() == Role.MANAGER && actor.id().equals(owner.managerId);
        if (actor.role() != Role.HR_ADMIN && !assignedManager) {
            throw ApiException.forbidden();
        }
        if (request.status != RequestStatus.PENDING) {
            throw invalidTransition();
        }
        String old = audit.snapshot(request);
        request.status = decision;
        request.approverId = actor.id();
        request.approverComment = comment;
        request.decidedAt = clock.instant();
        if (request.balanceReserved) {
            if (decision == RequestStatus.APPROVED) {
                balances.consume(owner.id, request.leaveTypeId, request.startDate.getYear(), days(request));
            } else {
                balances.releasePending(owner.id, request.leaveTypeId, request.startDate.getYear(), days(request));
            }
        }
        audit.record(decision == RequestStatus.APPROVED ? "APPROVE_LEAVE_REQUEST" : "REJECT_LEAVE_REQUEST",
                "LeaveRequest", request.id, old, request);
        events.publishEvent(new LeaveEvent(request.id, owner.id, "REQUEST_" + decision, true, false));
        return request;
    }

    public LeaveRequest cancel(Long id) {
        CurrentUser actor = access.user();
        Employee owner = lockOwner(id);
        LeaveRequest request = find(id);
        if (actor.role() != Role.HR_ADMIN && !actor.id().equals(owner.id)) {
            throw ApiException.forbidden();
        }
        boolean futureApproved = request.status == RequestStatus.APPROVED
                && LocalDate.now(clock).isBefore(request.startDate);
        if (request.status != RequestStatus.PENDING && !futureApproved) {
            throw invalidTransition();
        }
        doCancel(request, !actor.id().equals(owner.id));
        return request;
    }

    /** Used on deactivation; the caller holds the employee lock. */
    public void cancelAllPending(Long employeeId) {
        requests.findByEmployeeIdAndStatus(employeeId, RequestStatus.PENDING)
                .forEach(request -> doCancel(request, true));
    }

    private void doCancel(LeaveRequest request, boolean byHr) {
        String old = audit.snapshot(request);
        if (request.balanceReserved) {
            if (request.status == RequestStatus.PENDING) {
                balances.releasePending(request.employeeId, request.leaveTypeId, request.startDate.getYear(), days(request));
            } else {
                balances.restoreUsed(request.employeeId, request.leaveTypeId, request.startDate.getYear(), days(request));
            }
        }
        request.status = RequestStatus.CANCELLED;
        audit.record("CANCEL_LEAVE_REQUEST", "LeaveRequest", request.id, old, request);
        events.publishEvent(new LeaveEvent(request.id, request.employeeId, "REQUEST_CANCELLED", byHr, true));
    }

    @Transactional(readOnly = true)
    public LeaveRequest get(Long id) {
        LeaveRequest request = find(id);
        access.requireRead(request.employeeId);
        return request;
    }

    /** Scope is the set of visible employee ids, or null for unrestricted. */
    @Transactional(readOnly = true)
    public Page<LeaveRequest> search(Filter filter, Set<Long> scope, Pageable pageable) {
        if (filter.startDate() != null && filter.endDate() != null && filter.endDate().isBefore(filter.startDate())) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "End date is before start date");
        }
        if (filter.employeeId() != null && scope != null && !scope.contains(filter.employeeId())) {
            throw ApiException.forbidden();
        }
        Set<Long> department = filter.departmentId() == null ? null
                : employees.findByDepartmentId(filter.departmentId()).stream().map(e -> e.id).collect(Collectors.toSet());
        return requests.findAll((root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            for (Set<Long> ids : Arrays.asList(scope, department)) {
                if (ids != null) where.add(ids.isEmpty() ? cb.disjunction() : root.get("employeeId").in(ids));
            }
            if (filter.employeeId() != null) where.add(cb.equal(root.get("employeeId"), filter.employeeId()));
            if (filter.leaveTypeId() != null) where.add(cb.equal(root.get("leaveTypeId"), filter.leaveTypeId()));
            if (filter.status() != null) where.add(cb.equal(root.get("status"), filter.status()));
            if (filter.startDate() != null) where.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("endDate"), filter.startDate()));
            if (filter.endDate() != null) where.add(cb.lessThanOrEqualTo(root.<LocalDate>get("startDate"), filter.endDate()));
            return cb.and(where.toArray(new Predicate[0]));
        }, pageable);
    }

    public int chargeableDays(LocalDate start, LocalDate end) {
        Set<LocalDate> off = holidays.findByDateBetweenOrderByDate(start, end).stream()
                .map(h -> h.date).collect(Collectors.toSet());
        return (int) start.datesUntil(end.plusDays(1))
                .filter(d -> d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY)
                .filter(d -> !off.contains(d))
                .count();
    }

    private Employee lock(Long employeeId) {
        return employees.lockById(employeeId).orElseThrow(() -> ApiException.notFound("Employee"));
    }

    /** Locks before the request is loaded so its state is read after any concurrent change. */
    private Employee lockOwner(Long requestId) {
        return lock(requests.findEmployeeIdById(requestId)
                .orElseThrow(() -> ApiException.notFound("Leave request")));
    }

    private LeaveRequest find(Long id) {
        return requests.findById(id).orElseThrow(() -> ApiException.notFound("Leave request"));
    }

    private static BigDecimal days(LeaveRequest request) {
        return BigDecimal.valueOf(request.chargeableDays);
    }

    private static ApiException invalidTransition() {
        return ApiException.conflict("INVALID_STATUS_TRANSITION", "Operation is not allowed for this request");
    }
}
