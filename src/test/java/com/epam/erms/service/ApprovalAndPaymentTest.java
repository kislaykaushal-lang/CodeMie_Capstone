package com.epam.erms.service;

import static com.epam.erms.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.service.ApprovalService.Decision;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** EPMCDMETST-83608, 83601, 83609 */
@ExtendWith(MockitoExtension.class)
class ApprovalAndPaymentTest {
    @Mock ClaimRepository claims;
    @Mock ApprovalRepository approvals;
    @Mock UserRepository users;
    @Mock PaymentRepository payments;
    @Mock ClaimAccess access;
    @Mock AuditService audit;
    @Mock NotificationService notifications;

    private ApprovalService approvalService() {
        return new ApprovalService(claims, approvals, users, access, audit, notifications, Clock.systemUTC());
    }

    private Claim given(ClaimStatus status) {
        Claim claim = claim(1, 5, status);
        claim.assignedManagerId = 2L;
        when(access.find(1L)).thenReturn(claim);
        return claim;
    }

    @Test
    void assignedManagerApproves() {
        Claim claim = given(ClaimStatus.SUBMITTED);

        approvalService().decide(caller(2, Role.MANAGER), 1L, Decision.APPROVE, null);

        assertEquals(ClaimStatus.MANAGER_APPROVED, claim.status);
    }

    @Test
    void rejectWithoutCommentIsRefused() {
        Claim claim = given(ClaimStatus.SUBMITTED);

        assertThrows(ApiException.class,
                () -> approvalService().decide(caller(2, Role.MANAGER), 1L, Decision.REJECT, "  "));

        assertEquals(ClaimStatus.SUBMITTED, claim.status);
        verifyNoInteractions(approvals, audit, notifications);
    }

    @Test
    void financeCannotApproveBeforeManager() {
        given(ClaimStatus.SUBMITTED);

        ApiException ex = assertThrows(ApiException.class,
                () -> approvalService().decide(caller(3, Role.FINANCE), 1L, Decision.APPROVE, null));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void sameUserCannotGiveBothApprovals() {
        given(ClaimStatus.MANAGER_APPROVED).managerApproverId = 2L;

        ApiException ex = assertThrows(ApiException.class, () -> approvalService()
                .decide(caller(2, Role.MANAGER, Role.FINANCE), 1L, Decision.APPROVE, null));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void paidClaimCannotBePaidAgain() {
        given(ClaimStatus.PAID);
        PaymentService service = new PaymentService(payments, access, audit, notifications, Clock.systemUTC());

        ApiException ex = assertThrows(ApiException.class, () -> service.record(caller(3, Role.FINANCE),
                new PaymentService.PaymentRequest(1L, "REF-1", LocalDate.now())));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(payments, never()).save(any());
    }
}
