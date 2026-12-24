package com.epam.erms.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class DuplicateWarning {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long claimId;
    @Column(nullable = false) public Long lineItemId;
    @Column(nullable = false) public Long matchingLineItemId;
    @Column(nullable = false) public Instant createdAt;
}
