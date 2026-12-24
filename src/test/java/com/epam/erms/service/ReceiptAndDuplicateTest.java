package com.epam.erms.service;

import static com.epam.erms.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

/** EPMCDMETST-83600, 83599 */
@ExtendWith(MockitoExtension.class)
class ReceiptAndDuplicateTest {
    @Mock ReceiptRepository receipts;
    @Mock LineItemRepository items;
    @Mock DuplicateWarningRepository warnings;
    @Mock ClaimAccess access;
    @Mock AuditService audit;

    private void attachExpectingRejection(byte[] content) {
        when(access.editable(any(), any())).thenReturn(claim(1, 5, ClaimStatus.DRAFT));
        when(items.findById(10L)).thenReturn(Optional.of(item(10, 1, "30.00", "A")));
        ReceiptService service = new ReceiptService(receipts, items, access, audit, Clock.systemUTC());

        assertThrows(ApiException.class, () -> service.attach(caller(5, Role.EMPLOYEE), 1L, 10L,
                new MockMultipartFile("file", "r.pdf", "application/pdf", content)));
        verify(receipts, never()).save(any());
    }

    @Test
    void oversizedFileIsRejected() {
        attachExpectingRejection(new byte[6 * 1024 * 1024]);
    }

    @Test
    void renamedExecutableIsRejected() {
        attachExpectingRejection(new byte[] {'M', 'Z', 0, 0, 0, 0});
    }

    @Test
    void merchantMatchIgnoresCaseAndSpaces() {
        when(items.findDuplicateCandidates(any(), any(), any(), any()))
                .thenReturn(List.of(item(20, 2, "120.00", "Acme")));

        new DuplicateDetectionService(items, warnings, Clock.systemUTC())
                .detect(claim(1, 5, ClaimStatus.SUBMITTED), List.of(item(10, 1, "120.00", " acme ")));

        verify(warnings).save(any(DuplicateWarning.class));
    }
}
