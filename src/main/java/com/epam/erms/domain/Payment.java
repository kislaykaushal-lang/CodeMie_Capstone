package com.epam.erms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public Long claimId;
    @Column(nullable = false, unique = true, length = 50) public String paymentReference;
    @Column(nullable = false) public LocalDate paymentDate;
    @Column(nullable = false, precision = 12, scale = 2) public BigDecimal paidAmount;
    @Column(nullable = false) public Long recordedById;
    @Column(nullable = false) public Instant recordedAt;
}
