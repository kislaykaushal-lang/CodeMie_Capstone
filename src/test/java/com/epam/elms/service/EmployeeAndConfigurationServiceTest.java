package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.LeaveTypeRequest;
import com.epam.elms.domain.*;
import com.epam.elms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** EPMCDMETST-83510, EPMCDMETST-83511, EPMCDMETST-83515, EPMCDMETST-83514. */
@ExtendWith(MockitoExtension.class)
class EmployeeAndConfigurationServiceTest {
    @Mock EmployeeRepository employees;
    @Mock DepartmentRepository departments;
    @Mock PasswordEncoder encoder;
    @Mock AccrualService accrual;
    @Mock LeaveRequestService leaveRequests;
    @Mock AuditService audit;
    @Mock LeaveTypeRepository leaveTypes;
    @Mock HolidayRepository holidays;

    @InjectMocks EmployeeService employeeService;

    private static EmployeeService.EmployeeRequest data(Long managerId) {
        return new EmployeeService.EmployeeRequest("E1", "A", "B", "A@x.com", "password1", Role.EMPLOYEE,
                LocalDate.of(2025, 1, 1), 3L, managerId);
    }

    private static Employee employee(Long id, Long managerId, Role role) {
        Employee e = new Employee();
        e.id = id;
        e.employeeCode = "E" + id;
        e.email = "a@x.com";
        e.managerId = managerId;
        e.role = role;
        return e;
    }

    private static String codeOf(Runnable action) {
        return assertThrows(ApiException.class, action::run).getCode();
    }

    @Test
    void caseVariantDuplicateEmailSavesNothing() {
        when(employees.existsByEmail("a@x.com")).thenReturn(true);
        assertEquals("DUPLICATE_EMAIL", codeOf(() -> employeeService.create(data(null))));
        verify(employees, never()).save(any());
    }

    @Test
    void selfReportingIsRejected() {
        when(employees.lockById(1L)).thenReturn(Optional.of(employee(1L, null, Role.EMPLOYEE)));
        when(departments.findById(3L)).thenReturn(Optional.of(new Department()));
        assertEquals("SELF_REPORTING", codeOf(() -> employeeService.update(1L, data(1L))));
    }

    @Test
    void threeLevelCycleIsRejected() {
        when(employees.lockById(1L)).thenReturn(Optional.of(employee(1L, null, Role.MANAGER)));
        when(departments.findById(3L)).thenReturn(Optional.of(new Department()));
        when(employees.findById(2L)).thenReturn(Optional.of(employee(2L, 4L, Role.MANAGER)));
        when(employees.findById(4L)).thenReturn(Optional.of(employee(4L, 1L, Role.MANAGER)));
        assertEquals("CIRCULAR_REPORTING", codeOf(() -> employeeService.update(1L, data(2L))));
    }

    @Test
    void deactivationCancelsPendingAndCannotBeRepeated() {
        Employee e = employee(1L, null, Role.EMPLOYEE);
        when(employees.lockById(1L)).thenReturn(Optional.of(e));
        employeeService.deactivate(1L);
        assertFalse(e.active);
        assertEquals("ALREADY_INACTIVE", codeOf(() -> employeeService.deactivate(1L)));
        verify(leaveRequests, times(1)).cancelAllPending(1L);
    }

    @Test
    void departmentWithActiveEmployeesCannotBeDeactivated() {
        DepartmentService service = new DepartmentService(departments, employees, audit);
        when(departments.findById(3L)).thenReturn(Optional.of(new Department()));
        when(employees.existsByDepartmentIdAndActiveTrue(3L)).thenReturn(true);
        assertEquals("DEPARTMENT_IN_USE", codeOf(() -> service.deactivate(3L)));
    }

    @Test
    void carryForwardAboveEntitlementIsRejected() {
        LeaveTypeService service = new LeaveTypeService(leaveTypes, audit);
        LeaveTypeRequest request = new LeaveTypeRequest("Study", true, true, BigDecimal.ONE,
                AccrualMethod.UPFRONT, BigDecimal.TEN, null, 0, 0);
        assertEquals("INVALID_POLICY", codeOf(() -> service.create(request)));
        verify(leaveTypes, never()).save(any());
    }

    @Test
    void pastAndDuplicateHolidaysAreRejected() {
        HolidayService service = new HolidayService(holidays, audit,
                Clock.fixed(Instant.parse("2025-03-03T09:00:00Z"), ZoneOffset.UTC));
        assertEquals("PAST_HOLIDAY", codeOf(() -> service.create(LocalDate.of(2025, 3, 1), "Old")));
        when(holidays.existsByDate(LocalDate.of(2025, 5, 1))).thenReturn(true);
        assertEquals("DUPLICATE_HOLIDAY", codeOf(() -> service.create(LocalDate.of(2025, 5, 1), "May")));
    }
}
