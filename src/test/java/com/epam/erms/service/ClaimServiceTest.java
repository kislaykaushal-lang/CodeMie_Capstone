package com.epam.erms.service;

import static com.epam.erms.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.service.validation.PolicyValidationService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** EPMCDMETST-83607, 83606 */
@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {
    @Mock ClaimRepository claims;
    @Mock LineItemRepository items;
    @Mock CategoryRepository categories;
    @Mock ReceiptRepository receipts;
    @Mock DuplicateWarningRepository warnings;
    @Mock ApprovalRepository approvals;
    @Mock UserRepository users;
    @Mock ClaimAccess access;
    @Mock PolicyService policy;
    @Mock PolicyValidationService validation;
    @Mock DuplicateDetectionService duplicates;
    @Mock AuditService audit;
    @Mock NotificationService notifications;
    @Mock Clock clock;
    @InjectMocks ClaimService service;

    @Test
    void totalIsExact() {
        Claim claim = claim(1, 5, ClaimStatus.DRAFT);
        when(access.editable(any(), any())).thenReturn(claim);
        when(categories.existsById(1L)).thenReturn(true);
        when(items.findByClaimId(1L)).thenReturn(List.of(item(1, 1, "40.10", "A"), item(2, 1, "20.20", "B")));

        service.addItem(caller(5, Role.EMPLOYEE), 1L, new ClaimService.LineItemRequest(
                LocalDate.of(2025, 1, 1), 1L, new BigDecimal("20.20"), "B", null));

        assertEquals(new BigDecimal("60.30"), claim.totalAmount);
    }

    @Test
    void managerApprovedClaimCannotBeWithdrawn() {
        Claim claim = claim(1, 5, ClaimStatus.MANAGER_APPROVED);
        when(access.owned(any(), any())).thenReturn(claim);

        ApiException ex = assertThrows(ApiException.class, () -> service.withdraw(caller(5, Role.EMPLOYEE), 1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals(ClaimStatus.MANAGER_APPROVED, claim.status);
    }

    @Test
    void submittedClaimCannotBeEdited() {
        when(claims.findById(1L)).thenReturn(Optional.of(claim(1, 5, ClaimStatus.SUBMITTED)));

        ApiException ex = assertThrows(ApiException.class,
                () -> new ClaimAccess(claims).editable(caller(5, Role.EMPLOYEE), 1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void anotherEmployeesClaimIsDenied() {
        when(claims.findById(1L)).thenReturn(Optional.of(claim(1, 5, ClaimStatus.SUBMITTED)));

        ApiException ex = assertThrows(ApiException.class,
                () -> new ClaimAccess(claims).viewable(caller(6, Role.EMPLOYEE), 1L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
