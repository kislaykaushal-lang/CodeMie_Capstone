package com.epam.erms.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long recipientId;
    @Column(nullable = false, length = 500) public String message;
    @Column(length = 20) public String claimReference;
    @Column(length = 20) public String claimStatus;
    public boolean isRead;
    @Column(nullable = false) public Instant createdAt;
}
