package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ApprovalService {
    public enum Decision { APPROVE, REJECT, SEND_BACK }

    private final ClaimRepository claims;
    private final ApprovalRepository approvals;
    private final UserRepository users;
    private final ClaimAccess access;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public ApprovalService(ClaimRepository claims, ApprovalRepository approvals, UserRepository users,
            ClaimAccess access, AuditService audit, NotificationService notifications, Clock clock) {
        this.claims = claims;
        this.approvals = approvals;
        this.users = users;
        this.access = access;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<Claim> pending(CurrentUser me, int page, int size) {
        me.require(Role.MANAGER, Role.FINANCE);
        Specification<Claim> spec = (root, query, cb) -> {
            List<Predicate> any = new ArrayList<>();
            if (me.has(Role.MANAGER)) {
                any.add(cb.and(cb.equal(root.get("status"), ClaimStatus.SUBMITTED),
                        cb.equal(root.get("assignedManagerId"), me.id())));
            }
            if (me.has(Role.FINANCE)) {
                any.add(cb.and(cb.equal(root.get("status"), ClaimStatus.MANAGER_APPROVED),
                        cb.notEqual(root.get("ownerId"), me.id()),
                        cb.notEqual(root.get("managerApproverId"), me.id())));
            }
            return cb.or(any.toArray(Predicate[]::new));
        };
        return PageResponse.of(claims.findAll(spec, PageResponse.request(page, size)), c -> c);
    }

    public Claim decide(CurrentUser me, Long claimId, Decision decision, String comment) {
        Claim claim = access.find(claimId);
        if (claim.ownerId.equals(me.id())) {
            throw ApiException.forbidden();
        }
        Role actingAs = stage(me, claim);
        if (decision != Decision.APPROVE && (comment == null || comment.isBlank())) {
            throw ApiException.badRequest("A comment is required");
        }
        ClaimStatus from = claim.status;
        ClaimStatus target = switch (decision) {
            case REJECT -> ClaimStatus.REJECTED;
            case SEND_BACK -> ClaimStatus.SENT_BACK;
            case APPROVE -> actingAs == Role.MANAGER ? ClaimStatus.MANAGER_APPROVED : ClaimStatus.FINANCE_APPROVED;
        };
        claim.status = target;
        claim.updatedAt = clock.instant();
        if (target == ClaimStatus.MANAGER_APPROVED) {
            claim.managerApproverId = me.id();
        }
        if (target == ClaimStatus.FINANCE_APPROVED) {
            claim.financeApprovedAt = clock.instant();
        }

        Approval approval = new Approval();
        approval.claimId = claimId;
        approval.approverId = me.id();
        approval.approvalType = actingAs.name();
        approval.decision = decision.name();
        approval.comment = comment;
        approval.decidedAt = clock.instant();
        approvals.save(approval);

        audit.record(me, actingAs, "CLAIM", claimId, actingAs.name() + "_" + decision.name(), "status=" + from,
                "status=" + target, comment);
        notifications.notify(claim.ownerId, claim, "status is now " + target);
        if (target == ClaimStatus.MANAGER_APPROVED) {
            users.findActiveByRole(Role.FINANCE).stream()
                    .filter(u -> !u.id.equals(claim.ownerId) && !u.id.equals(me.id()))
                    .forEach(u -> notifications.notify(u.id, claim, "awaiting finance review"));
        }
        return claim;
    }

    /** Returns the role the caller acts in for the claim's current stage. */
    private Role stage(CurrentUser me, Claim claim) {
        boolean assignedManager = me.has(Role.MANAGER) && me.id().equals(claim.assignedManagerId);
        boolean finance = me.has(Role.FINANCE);
        if (claim.status == ClaimStatus.SUBMITTED && assignedManager) {
            return Role.MANAGER;
        }
        if (claim.status == ClaimStatus.MANAGER_APPROVED && finance) {
            if (me.id().equals(claim.managerApproverId)) {
                throw ApiException.forbidden();
            }
            return Role.FINANCE;
        }
        if (assignedManager || finance) {
            throw ApiException.conflict("Action is not allowed in status " + claim.status);
        }
        throw ApiException.forbidden();
    }
}
