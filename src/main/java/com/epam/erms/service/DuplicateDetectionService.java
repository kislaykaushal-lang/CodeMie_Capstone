package com.epam.erms.service;

import com.epam.erms.domain.*;
import com.epam.erms.repository.DuplicateWarningRepository;
import com.epam.erms.repository.LineItemRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DuplicateDetectionService {
    private final LineItemRepository items;
    private final DuplicateWarningRepository warnings;
    private final Clock clock;

    public DuplicateDetectionService(LineItemRepository items, DuplicateWarningRepository warnings, Clock clock) {
        this.items = items;
        this.warnings = warnings;
        this.clock = clock;
    }

    /** Rebuilds the claim's warnings. Never blocks submission. */
    public void detect(Claim claim, List<LineItem> claimItems) {
        warnings.deleteByClaimId(claim.id);
        for (LineItem item : claimItems) {
            for (LineItem other : items.findDuplicateCandidates(claim.ownerId, item.expenseDate, item.categoryId,
                    List.of(ClaimStatus.REJECTED, ClaimStatus.CANCELLED))) {
                if (!other.id.equals(item.id) && other.amount.compareTo(item.amount) == 0
                        && normalize(other.merchant).equals(normalize(item.merchant))) {
                    DuplicateWarning w = new DuplicateWarning();
                    w.claimId = claim.id;
                    w.lineItemId = item.id;
                    w.matchingLineItemId = other.id;
                    w.createdAt = clock.instant();
                    warnings.save(w);
                }
            }
        }
    }

    static String normalize(String merchant) {
        return merchant.strip().toLowerCase(Locale.ROOT);
    }
}
