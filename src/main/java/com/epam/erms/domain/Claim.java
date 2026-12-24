package com.epam.erms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "claim", indexes = {@Index(columnList = "ownerId"), @Index(columnList = "status"), @Index(columnList = "assignedManagerId")})
public class Claim {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Version public long version;
    @Column(nullable = false, unique = true, length = 20) public String reference;
    @Column(nullable = false, length = 100) public String title;
    @Column(nullable = false, length = 2000) public String businessPurpose;
    @Column(nullable = false, precision = 12, scale = 2) public BigDecimal totalAmount = new BigDecimal("0.00");
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public ClaimStatus status = ClaimStatus.DRAFT;
    @Column(nullable = false) public Long ownerId;
    public Long assignedManagerId;
    public Long managerApproverId;
    @Column(nullable = false) public Instant createdAt;
    public Instant submittedAt;
    public Instant financeApprovedAt;
    @Column(nullable = false) public Instant updatedAt;
}
