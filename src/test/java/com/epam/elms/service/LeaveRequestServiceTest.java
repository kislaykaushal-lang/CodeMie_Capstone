package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.CurrentUser;
import com.epam.elms.domain.*;
import com.epam.elms.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** EPMCDMETST-83523 (US-09), EPMCDMETST-83516 (US-10), EPMCDMETST-83520 (US-11). */
@ExtendWith(MockitoExtension.class)
class LeaveRequestServiceTest {
    @Mock LeaveRequestRepository requests;
    @Mock EmployeeRepository employees;
    @Mock LeaveTypeRepository leaveTypes;
    @Mock HolidayRepository holidays;
    @Mock BalanceService balances;
    @Mock AccessService access;
    @Mock AuditService audit;
    @Mock ApplicationEventPublisher events;

    LeaveRequestService service;
    Employee employee = new Employee();
    LeaveType type = new LeaveType();

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2025-03-03T09:00:00Z"), ZoneOffset.UTC);
        service = new LeaveRequestService(requests, employees, leaveTypes, holidays, balances, access, audit, events, clock);
        employee.id = 1L;
        employee.managerId = 5L;
        employee.joiningDate = LocalDate.of(2024, 1, 1);
        type.id = 2L;
        type.balanceControlled = true;
        type.minNoticeDays = 1;
    }

    private void asApplicant() {
        when(access.user()).thenReturn(new CurrentUser(1L, Role.EMPLOYEE));
        when(employees.lockById(1L)).thenReturn(Optional.of(employee));
        when(leaveTypes.findById(2L)).thenReturn(Optional.of(type));
    }

    private LeaveRequest existing(RequestStatus status, LocalDate start, CurrentUser actor) {
        LeaveRequest request = new LeaveRequest();
        request.id = 10L;
        request.employeeId = 1L;
        request.leaveTypeId = 2L;
        request.startDate = start;
        request.endDate = start;
        request.chargeableDays = 1;
        request.status = status;
        request.balanceReserved = true;
        when(access.user()).thenReturn(actor);
        when(requests.findEmployeeIdById(10L)).thenReturn(Optional.of(1L));
        when(employees.lockById(1L)).thenReturn(Optional.of(employee));
        when(requests.findById(10L)).thenReturn(Optional.of(request));
        return request;
    }

    private static String codeOf(Runnable action) {
        return assertThrows(ApiException.class, action::run).getCode();
    }

    @Test
    void validRequestIsPendingAndReservesChargeableDays() {
        asApplicant();
        LeaveRequest result = service.submit(2L, LocalDate.of(2025, 3, 10), LocalDate.of(2025, 3, 12), "trip");
        assertEquals(RequestStatus.PENDING, result.status);
        assertEquals(3, result.chargeableDays);
        verify(balances).reserve(1L, 2L, 2025, BigDecimal.valueOf(3));
        verify(events).publishEvent(any(LeaveEvent.class));
    }

    @Test
    void endBeforeStartIsRejected() {
        asApplicant();
        assertEquals("INVALID_DATE_RANGE",
                codeOf(() -> service.submit(2L, LocalDate.of(2025, 3, 12), LocalDate.of(2025, 3, 10), "x")));
        verifyNoInteractions(balances);
    }

    @Test
    void weekendOnlyRangeIsRejected() {
        asApplicant();
        assertEquals("NO_CHARGEABLE_DAYS",
                codeOf(() -> service.submit(2L, LocalDate.of(2025, 3, 8), LocalDate.of(2025, 3, 9), "x")));
        verify(requests, never()).save(any());
    }

    @Test
    void dateBeforeJoiningIsRejected() {
        asApplicant();
        employee.joiningDate = LocalDate.of(2025, 4, 1);
        assertEquals("START_BEFORE_JOINING",
                codeOf(() -> service.submit(2L, LocalDate.of(2025, 3, 10), LocalDate.of(2025, 3, 10), "x")));
    }

    @Test
    void overlapIsRejectedWithoutReservation() {
        asApplicant();
        LocalDate day = LocalDate.of(2025, 3, 10);
        when(requests.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                eqId(), any(), org.mockito.ArgumentMatchers.eq(day), org.mockito.ArgumentMatchers.eq(day)))
                .thenReturn(true);
        assertEquals("OVERLAP_DETECTED", codeOf(() -> service.submit(2L, day, day, "x")));
        verifyNoInteractions(balances);
    }

    private static Long eqId() {
        return org.mockito.ArgumentMatchers.eq(1L);
    }

    @Test
    void approvalConsumesReservedDaysAndRecordsApprover() {
        existing(RequestStatus.PENDING, LocalDate.of(2025, 3, 10), new CurrentUser(5L, Role.MANAGER));
        LeaveRequest result = service.approve(10L, null);
        assertEquals(RequestStatus.APPROVED, result.status);
        assertEquals(5L, result.approverId);
        assertNotNull(result.decidedAt);
        verify(balances).consume(1L, 2L, 2025, BigDecimal.valueOf(1));
    }

    @Test
    void selfApprovalIsRefused() {
        existing(RequestStatus.PENDING, LocalDate.of(2025, 3, 10), new CurrentUser(1L, Role.HR_ADMIN));
        assertEquals("SELF_APPROVAL_NOT_ALLOWED", codeOf(() -> service.approve(10L, null)));
    }

    @Test
    void unrelatedManagerCannotDecide() {
        existing(RequestStatus.PENDING, LocalDate.of(2025, 3, 10), new CurrentUser(9L, Role.MANAGER));
        assertEquals("UNAUTHORIZED_ACCESS", codeOf(() -> service.approve(10L, null)));
        verifyNoInteractions(balances);
    }

    @Test
    void rejectionRequiresComment() {
        assertEquals("COMMENT_REQUIRED", codeOf(() -> service.reject(10L, " ")));
    }

    @Test
    void approvedLeaveCannotBeCancelledOnStartDate() {
        existing(RequestStatus.APPROVED, LocalDate.of(2025, 3, 3), new CurrentUser(1L, Role.EMPLOYEE));
        assertEquals("INVALID_STATUS_TRANSITION", codeOf(() -> service.cancel(10L)));
        verifyNoInteractions(balances);
    }

    @Test
    void futureApprovedLeaveIsCancelledAndRestored() {
        existing(RequestStatus.APPROVED, LocalDate.of(2025, 3, 4), new CurrentUser(1L, Role.EMPLOYEE));
        assertEquals(RequestStatus.CANCELLED, service.cancel(10L).status);
        verify(balances).restoreUsed(1L, 2L, 2025, BigDecimal.valueOf(1));
    }
}
