package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.PaymentRepository;
import com.epam.erms.security.CurrentUser;
import jakarta.validation.constraints.*;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentService {
    public record PaymentRequest(@NotNull Long claimId, @NotBlank @Size(max = 50) String paymentReference,
            @NotNull LocalDate paymentDate) {
    }

    private final PaymentRepository payments;
    private final ClaimAccess access;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public PaymentService(PaymentRepository payments, ClaimAccess access, AuditService audit,
            NotificationService notifications, Clock clock) {
        this.payments = payments;
        this.access = access;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    public Payment record(CurrentUser me, PaymentRequest r) {
        me.require(Role.FINANCE);
        Claim claim = access.find(r.claimId());
        if (claim.ownerId.equals(me.id())) {
            throw ApiException.forbidden();
        }
        if (claim.status == ClaimStatus.PAID || payments.existsByClaimId(claim.id)) {
            throw ApiException.conflict("Claim is already paid");
        }
        if (claim.status != ClaimStatus.FINANCE_APPROVED) {
            throw ApiException.conflict("Action is not allowed in status " + claim.status);
        }
        String reference = r.paymentReference().strip();
        if (payments.existsByPaymentReference(reference)) {
            throw ApiException.conflict("Payment reference already used");
        }
        LocalDate approvedOn = LocalDate.ofInstant(claim.financeApprovedAt, ZoneOffset.UTC);
        if (r.paymentDate().isAfter(LocalDate.now(clock)) || r.paymentDate().isBefore(approvedOn)) {
            throw ApiException.badRequest("Payment date must be between the finance approval date and today");
        }
        Payment payment = new Payment();
        payment.claimId = claim.id;
        payment.paymentReference = reference;
        payment.paymentDate = r.paymentDate();
        payment.paidAmount = claim.totalAmount;
        payment.recordedById = me.id();
        payment.recordedAt = clock.instant();
        payments.save(payment);
        claim.status = ClaimStatus.PAID;
        claim.updatedAt = clock.instant();
        audit.record(me, Role.FINANCE, "CLAIM", claim.id, "PAYMENT", "status=FINANCE_APPROVED",
                "status=PAID, reference=" + reference + ", amount=" + payment.paidAmount, null);
        notifications.notify(claim.ownerId, claim, "reimbursement payment recorded");
        return payment;
    }
}
