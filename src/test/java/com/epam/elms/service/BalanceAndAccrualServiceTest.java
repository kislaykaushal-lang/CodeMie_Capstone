package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.*;
import com.epam.elms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** EPMCDMETST-83518 (US-07), EPMCDMETST-83519 (US-08). */
@ExtendWith(MockitoExtension.class)
class BalanceAndAccrualServiceTest {
    @Mock BalanceRepository balances;
    @Mock EmployeeRepository employees;
    @Mock LeaveTypeRepository leaveTypes;
    @Mock AuditService audit;
    @Mock BalanceService balanceService;

    private BalanceService service() {
        return new BalanceService(balances, employees, leaveTypes, audit);
    }

    private static Balance balance(String entitled) {
        Balance b = new Balance();
        b.entitled = new BigDecimal(entitled);
        return b;
    }

    @Test
    void availableFollowsFormula() {
        Balance b = balance("10");
        b.carriedForward = new BigDecimal("2");
        b.adjustment = new BigDecimal("1");
        b.used = new BigDecimal("3");
        b.pending = new BigDecimal("4");
        assertEquals(new BigDecimal("6"), b.getAvailable());
    }

    @Test
    void reservingMoreThanAvailableIsRejected() {
        when(balances.findByEmployeeIdAndLeaveTypeIdAndYear(1L, 2L, 2025)).thenReturn(Optional.of(balance("2")));
        ApiException e = assertThrows(ApiException.class,
                () -> service().reserve(1L, 2L, 2025, new BigDecimal("3")));
        assertEquals("INSUFFICIENT_BALANCE", e.getCode());
    }

    @Test
    void zeroAdjustmentOrMissingReasonIsRejected() {
        assertThrows(ApiException.class, () -> service().adjust(1L, 2L, 2025, BigDecimal.ZERO, "r"));
        assertThrows(ApiException.class, () -> service().adjust(1L, 2L, 2025, BigDecimal.ONE, " "));
        verifyNoInteractions(balances, audit);
    }

    @Test
    void fullYearAccrualEqualsEntitlement() {
        assertEquals(new BigDecimal("10.00"), AccrualService.share(BigDecimal.TEN, 12));
        assertEquals(new BigDecimal("0.83"), AccrualService.share(BigDecimal.TEN, 1));
        assertEquals(new BigDecimal("2.00"), AccrualService.share(new BigDecimal("24"), 1));
    }

    @Test
    void carryForwardIsCappedAndNotRepeated() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        AccrualService accrual = new AccrualService(employees, leaveTypes, balances, balanceService, clock);
        Employee employee = new Employee();
        employee.id = 1L;
        LeaveType type = new LeaveType();
        type.id = 2L;
        type.balanceControlled = true;
        type.carryForwardLimit = new BigDecimal("5");
        Balance source = balance("20");
        Balance target = new Balance();
        when(employees.findByActiveTrue()).thenReturn(List.of(employee));
        when(leaveTypes.findByActive(true)).thenReturn(List.of(type));
        when(balances.findByEmployeeIdAndLeaveTypeIdAndYear(1L, 2L, 2025)).thenReturn(Optional.of(source));
        when(balanceService.getOrCreate(1L, 2L, 2026)).thenReturn(target);
        doAnswer(call -> {
            call.<Runnable>getArgument(2).run();
            return null;
        }).when(balanceService).change(eq(target), eq("CARRY_FORWARD"), any());

        accrual.carryForward(2025);
        accrual.carryForward(2025);

        assertEquals(new BigDecimal("5"), target.carriedForward);
        verify(balanceService, times(1)).change(eq(target), eq("CARRY_FORWARD"), any());
    }
}
