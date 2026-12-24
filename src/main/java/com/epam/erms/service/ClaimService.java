package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.common.Violation;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.validation.PolicyValidationService;
import com.epam.erms.service.validation.SubmissionContext;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClaimService {
    public record ClaimRequest(@NotBlank @Size(max = 100) String title,
            @NotBlank @Size(max = 2000) String businessPurpose, Long version) {
    }

    public record LineItemRequest(@NotNull LocalDate expenseDate, @NotNull Long categoryId,
            @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
            @NotBlank @Size(max = 100) String merchant, @Size(max = 255) String description) {
    }

    public record ClaimDetail(Claim claim, List<LineItem> lineItems, List<ReceiptInfo> receipts,
            List<DuplicateWarning> duplicateWarnings, List<Approval> approvals) {
    }

    private final ClaimRepository claims;
    private final LineItemRepository items;
    private final CategoryRepository categories;
    private final ReceiptRepository receipts;
    private final DuplicateWarningRepository warnings;
    private final ApprovalRepository approvals;
    private final UserRepository users;
    private final ClaimAccess access;
    private final PolicyService policy;
    private final PolicyValidationService validation;
    private final DuplicateDetectionService duplicates;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public ClaimService(ClaimRepository claims, LineItemRepository items, CategoryRepository categories,
            ReceiptRepository receipts, DuplicateWarningRepository warnings, ApprovalRepository approvals,
            UserRepository users, ClaimAccess access, PolicyService policy, PolicyValidationService validation,
            DuplicateDetectionService duplicates, AuditService audit, NotificationService notifications, Clock clock) {
        this.claims = claims;
        this.items = items;
        this.categories = categories;
        this.receipts = receipts;
        this.warnings = warnings;
        this.approvals = approvals;
        this.users = users;
        this.access = access;
        this.policy = policy;
        this.validation = validation;
        this.duplicates = duplicates;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    public Claim create(CurrentUser me, ClaimRequest r) {
        me.require(Role.EMPLOYEE, Role.MANAGER, Role.FINANCE, Role.ADMIN);
        Claim claim = new Claim();
        claim.reference = "EXP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        claim.title = r.title();
        claim.businessPurpose = r.businessPurpose();
        claim.ownerId = me.id();
        claim.createdAt = clock.instant();
        claim.updatedAt = claim.createdAt;
        claims.save(claim);
        audit.record(me, Role.EMPLOYEE, "CLAIM", claim.id, "CREATE", null, "status=DRAFT, title=" + claim.title, null);
        return claim;
    }

    @Transactional(readOnly = true)
    public ClaimDetail get(CurrentUser me, Long id) {
        return detail(access.viewable(me, id));
    }

    public Claim update(CurrentUser me, Long id, ClaimRequest r) {
        Claim claim = access.editable(me, id);
        if (r.version() != null && r.version() != claim.version) {
            throw ApiException.conflict("Claim was modified by another request");
        }
        String before = "title=" + claim.title + ", purpose=" + claim.businessPurpose;
        claim.title = r.title();
        claim.businessPurpose = r.businessPurpose();
        claim.updatedAt = clock.instant();
        audit.record(me, Role.EMPLOYEE, "CLAIM", id, "UPDATE", before,
                "title=" + claim.title + ", purpose=" + claim.businessPurpose, null);
        return claim;
    }

    public void cancel(CurrentUser me, Long id) {
        Claim claim = access.owned(me, id);
        requireStatus(claim, ClaimStatus.DRAFT);
        transition(me, claim, ClaimStatus.CANCELLED, "CANCEL");
    }

    public LineItem addItem(CurrentUser me, Long claimId, LineItemRequest r) {
        Claim claim = access.editable(me, claimId);
        LineItem item = new LineItem();
        item.claimId = claimId;
        apply(item, r);
        items.save(item);
        recalculate(claim);
        audit.record(me, Role.EMPLOYEE, "CLAIM", claimId, "ITEM_ADD", null, describe(item), null);
        return item;
    }

    public LineItem updateItem(CurrentUser me, Long claimId, Long itemId, LineItemRequest r) {
        Claim claim = access.editable(me, claimId);
        LineItem item = item(claimId, itemId);
        String before = describe(item);
        apply(item, r);
        items.save(item);
        recalculate(claim);
        audit.record(me, Role.EMPLOYEE, "CLAIM", claimId, "ITEM_UPDATE", before, describe(item), null);
        return item;
    }

    public void removeItem(CurrentUser me, Long claimId, Long itemId) {
        Claim claim = access.editable(me, claimId);
        LineItem item = item(claimId, itemId);
        receipts.deleteByLineItemId(itemId);
        warnings.deleteByLineItemIdOrMatchingLineItemId(itemId, itemId);
        items.delete(item);
        recalculate(claim);
        audit.record(me, Role.EMPLOYEE, "CLAIM", claimId, "ITEM_REMOVE", describe(item), null, null);
    }

    /** Submits a DRAFT claim or resubmits a SENT_BACK claim; review restarts with the manager. */
    public Claim submit(CurrentUser me, Long id) {
        Claim claim = access.editable(me, id);
        User owner = users.findById(claim.ownerId).orElseThrow(() -> ApiException.notFound("User"));
        User approver = owner.managerId == null ? null : users.findById(owner.managerId).orElse(null);
        List<LineItem> claimItems = items.findByClaimId(id);
        Map<Long, Category> byId = categories.findAll().stream()
                .collect(Collectors.toMap(c -> c.id, Function.identity()));
        Set<Long> withReceipt = claimItems.stream().map(i -> i.id).filter(receipts::existsByLineItemId)
                .collect(Collectors.toSet());
        List<Violation> violations = validation.validate(new SubmissionContext(claimItems, byId, withReceipt,
                policy.config(), LocalDate.now(clock), approver));
        if (!violations.isEmpty()) {
            throw ApiException.violations(violations);
        }
        String action = claim.status == ClaimStatus.SENT_BACK ? "RESUBMIT" : "SUBMIT";
        claim.assignedManagerId = approver.id;
        claim.managerApproverId = null;
        claim.financeApprovedAt = null;
        claim.submittedAt = clock.instant();
        transition(me, claim, ClaimStatus.SUBMITTED, action);
        duplicates.detect(claim, claimItems);
        notifications.notify(approver.id, claim, "submitted for your review");
        return claim;
    }

    public Claim withdraw(CurrentUser me, Long id) {
        Claim claim = access.owned(me, id);
        requireStatus(claim, ClaimStatus.SUBMITTED);
        transition(me, claim, ClaimStatus.DRAFT, "WITHDRAW");
        return claim;
    }

    private ClaimDetail detail(Claim claim) {
        List<LineItem> claimItems = items.findByClaimId(claim.id);
        List<ReceiptInfo> info = claimItems.isEmpty() ? List.of()
                : receipts.findInfoByLineItemIds(claimItems.stream().map(i -> i.id).toList());
        return new ClaimDetail(claim, claimItems, info, warnings.findByClaimId(claim.id),
                approvals.findByClaimIdOrderByIdAsc(claim.id));
    }

    private void transition(CurrentUser me, Claim claim, ClaimStatus target, String action) {
        ClaimStatus from = claim.status;
        claim.status = target;
        claim.updatedAt = clock.instant();
        audit.record(me, Role.EMPLOYEE, "CLAIM", claim.id, action, "status=" + from, "status=" + target, null);
    }

    private void requireStatus(Claim claim, ClaimStatus required) {
        if (claim.status != required) {
            throw ApiException.conflict("Action is not allowed in status " + claim.status);
        }
    }

    private LineItem item(Long claimId, Long itemId) {
        return items.findById(itemId).filter(i -> i.claimId.equals(claimId))
                .orElseThrow(() -> ApiException.notFound("Line item"));
    }

    private void apply(LineItem item, LineItemRequest r) {
        if (!categories.existsById(r.categoryId())) {
            throw ApiException.badRequest("Unknown category");
        }
        item.expenseDate = r.expenseDate();
        item.categoryId = r.categoryId();
        item.amount = r.amount().setScale(2);
        item.merchant = r.merchant().strip();
        item.description = r.description();
    }

    private void recalculate(Claim claim) {
        claim.totalAmount = items.findByClaimId(claim.id).stream().map(i -> i.amount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        claim.updatedAt = clock.instant();
    }

    private String describe(LineItem i) {
        return "item=" + i.id + ", date=" + i.expenseDate + ", category=" + i.categoryId + ", amount=" + i.amount
                + ", merchant=" + i.merchant;
    }
}
