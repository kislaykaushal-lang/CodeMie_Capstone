package com.epam.erms.repository;

import com.epam.erms.domain.Claim;
import com.epam.erms.domain.ClaimStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ClaimRepository extends JpaRepository<Claim, Long>, JpaSpecificationExecutor<Claim> {
    List<Claim> findByOwnerIdAndStatus(Long ownerId, ClaimStatus status);

    List<Claim> findByStatus(ClaimStatus status);
}
