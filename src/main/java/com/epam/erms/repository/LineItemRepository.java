package com.epam.erms.repository;

import com.epam.erms.domain.ClaimStatus;
import com.epam.erms.domain.LineItem;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LineItemRepository extends JpaRepository<LineItem, Long> {
    List<LineItem> findByClaimId(Long claimId);

    List<LineItem> findByClaimIdIn(Collection<Long> claimIds);

    boolean existsByCategoryId(Long categoryId);

    @Query("select l from LineItem l, Claim c where l.claimId = c.id and c.ownerId = :ownerId "
            + "and l.expenseDate = :date and l.categoryId = :categoryId and c.status not in :excluded")
    List<LineItem> findDuplicateCandidates(@Param("ownerId") Long ownerId, @Param("date") LocalDate date,
            @Param("categoryId") Long categoryId, @Param("excluded") Collection<ClaimStatus> excluded);
}
