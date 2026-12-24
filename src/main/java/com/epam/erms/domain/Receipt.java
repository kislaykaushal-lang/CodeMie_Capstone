package com.epam.erms.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Receipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long lineItemId;
    @Column(nullable = false) public String fileName;
    @Column(nullable = false, length = 50) public String contentType;
    public long fileSize;
    @Lob @Column(nullable = false, length = 5242880) public byte[] content;
    @Column(nullable = false) public Instant uploadedAt;
}
