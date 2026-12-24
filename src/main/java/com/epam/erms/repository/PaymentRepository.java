package com.epam.erms.repository;

import com.epam.erms.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    boolean existsByClaimId(Long claimId);

    boolean existsByPaymentReference(String paymentReference);
}
