package com.epam.erms.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Approval {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long claimId;
    @Column(nullable = false) public Long approverId;
    @Column(nullable = false, length = 20) public String approvalType;
    @Column(nullable = false, length = 20) public String decision;
    @Column(name = "decision_comment", length = 2000) public String comment;
    @Column(nullable = false) public Instant decidedAt;
}
