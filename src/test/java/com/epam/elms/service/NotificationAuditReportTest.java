package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.Pages;
import com.epam.elms.domain.*;
import com.epam.elms.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** EPMCDMETST-83517 (US-12), EPMCDMETST-83521 (US-13), EPMCDMETST-83522 (US-14). */
@ExtendWith(MockitoExtension.class)
class NotificationAuditReportTest {
    @Mock NotificationRepository notifications;
    @Mock EmployeeRepository employees;
    @Mock PlatformTransactionManager transactions;
    @Mock AuditLogRepository auditLogs;
    @Mock LeaveRequestService leaveRequests;
    @Mock BalanceRepository balances;
    @Mock AccessService access;

    @Test
    void hrIsNotifiedWhenThereIsNoManager() {
        Employee applicant = new Employee();
        applicant.id = 1L;
        Employee hr = new Employee();
        hr.id = 7L;
        when(employees.findById(1L)).thenReturn(Optional.of(applicant));
        when(employees.findByRoleAndActiveTrue(Role.HR_ADMIN)).thenReturn(List.of(hr));

        new NotificationService(notifications, employees, transactions)
                .record(new LeaveEvent(10L, 1L, "REQUEST_SUBMITTED", false, true));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(saved.capture());
        assertEquals(7L, saved.getValue().recipientId);
    }

    @Test
    void anotherUsersNotificationIsNotAccessible() {
        Notification n = new Notification();
        n.recipientId = 2L;
        when(notifications.findById(3L)).thenReturn(Optional.of(n));
        NotificationService service = new NotificationService(notifications, employees, transactions);
        assertThrows(ApiException.class, () -> service.markRead(3L, 1L));
        assertFalse(n.read);
    }

    @Test
    void auditEntryMasksSensitiveText() {
        AuditService service = new AuditService(auditLogs, new ObjectMapper(),
                Clock.fixed(Instant.parse("2025-03-03T09:00:00Z"), ZoneOffset.UTC));

        service.record("SUBMIT_LEAVE_REQUEST", "LeaveRequest", 10L, null, Map.of("reason", "medical"));

        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogs).save(saved.capture());
        assertEquals("SYSTEM", saved.getValue().actorType);
        assertNotNull(saved.getValue().occurredAt);
        assertFalse(saved.getValue().newValue.contains("medical"));
    }

    @Test
    void outOfScopeEmployeeFilterIsRefused() {
        when(access.visibleIds(false)).thenReturn(Set.of(1L));
        ReportService service = new ReportService(leaveRequests, balances, employees, access);
        assertThrows(ApiException.class,
                () -> service.balanceSummary(2L, null, null, 2025, Pages.of(0, 20)));
        verifyNoInteractions(balances);
    }

    @Test
    void pageSizeAboveHundredIsRejected() {
        assertThrows(ApiException.class, () -> Pages.of(0, 101));
    }
}
