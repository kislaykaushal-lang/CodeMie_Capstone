package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.Claim;
import com.epam.erms.domain.ClaimStatus;
import com.epam.erms.domain.Role;
import com.epam.erms.repository.ClaimRepository;
import com.epam.erms.security.CurrentUser;
import org.springframework.stereotype.Component;

/** Single place for claim visibility and ownership rules. */
@Component
public class ClaimAccess {
    private final ClaimRepository claims;

    public ClaimAccess(ClaimRepository claims) {
        this.claims = claims;
    }

    public boolean canView(CurrentUser me, Claim claim) {
        if (claim.ownerId.equals(me.id()) || me.has(Role.AUDITOR)) {
            return true;
        }
        if (claim.status == ClaimStatus.DRAFT) {
            return false;
        }
        return me.has(Role.FINANCE) || (me.has(Role.MANAGER) && me.id().equals(claim.assignedManagerId));
    }

    public Claim find(Long claimId) {
        return claims.findById(claimId).orElseThrow(() -> ApiException.notFound("Claim"));
    }

    public Claim viewable(CurrentUser me, Long claimId) {
        Claim claim = find(claimId);
        if (!canView(me, claim)) {
            throw ApiException.forbidden();
        }
        return claim;
    }

    public Claim owned(CurrentUser me, Long claimId) {
        Claim claim = find(claimId);
        if (!claim.ownerId.equals(me.id())) {
            throw ApiException.forbidden();
        }
        me.require(Role.EMPLOYEE, Role.MANAGER, Role.FINANCE, Role.ADMIN);
        return claim;
    }

    public Claim editable(CurrentUser me, Long claimId) {
        Claim claim = owned(me, claimId);
        if (!claim.status.editable()) {
            throw ApiException.conflict("Claim cannot be edited in status " + claim.status);
        }
        return claim;
    }
}
