package com.epam.erms.service;

import static com.epam.erms.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

/** EPMCDMETST-83604, 83603, 83605 */
@ExtendWith(MockitoExtension.class)
class NotificationAuditReportTest {
    @Mock NotificationRepository notifications;
    @Mock ClaimRepository claims;
    @Mock LineItemRepository items;
    @Mock CategoryRepository categories;
    @Mock UserRepository users;

    @Test
    void anotherUsersNotificationIsDenied() {
        Notification n = new Notification();
        n.recipientId = 5L;
        when(notifications.findById(1L)).thenReturn(Optional.of(n));

        ApiException ex = assertThrows(ApiException.class,
                () -> new NotificationService(notifications, Clock.systemUTC()).markRead(caller(6, Role.EMPLOYEE), 1L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertFalse(n.isRead);
    }

    @Test
    void auditRepositoryExposesNoUpdateOrDelete() {
        assertTrue(Arrays.stream(AuditEntryRepository.class.getMethods())
                .noneMatch(m -> m.getName().startsWith("delete") || m.getName().startsWith("update")));
    }

    @Test
    void unpaidTotalReconciles() {
        Claim first = claim(1, 5, ClaimStatus.FINANCE_APPROVED);
        first.totalAmount = new BigDecimal("100.00");
        Claim second = claim(2, 5, ClaimStatus.FINANCE_APPROVED);
        second.totalAmount = new BigDecimal("50.50");
        when(claims.findByStatus(ClaimStatus.FINANCE_APPROVED)).thenReturn(List.of(first, second));
        when(claims.findAll(ArgumentMatchers.<Specification<Claim>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(first, second)));

        var report = new ReportService(claims, items, categories, users).unpaid(caller(3, Role.FINANCE), 0, 20);

        assertEquals(new BigDecimal("150.50"), report.total());
    }

    @Test
    void employeeCannotRequestReports() {
        ReportService service = new ReportService(claims, items, categories, users);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.totals(caller(1, Role.EMPLOYEE), "status", null, null));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
