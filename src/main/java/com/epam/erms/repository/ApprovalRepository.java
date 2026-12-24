package com.epam.erms.repository;

import com.epam.erms.domain.Approval;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {
    List<Approval> findByClaimIdOrderByIdAsc(Long claimId);
}
