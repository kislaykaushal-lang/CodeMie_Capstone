package com.epam.erms.repository;

import com.epam.erms.domain.DuplicateWarning;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DuplicateWarningRepository extends JpaRepository<DuplicateWarning, Long> {
    List<DuplicateWarning> findByClaimId(Long claimId);

    void deleteByClaimId(Long claimId);

    void deleteByLineItemIdOrMatchingLineItemId(Long lineItemId, Long matchingLineItemId);
}
