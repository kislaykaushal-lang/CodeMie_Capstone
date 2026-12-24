package com.epam.erms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "line_item", indexes = {@Index(columnList = "claimId"), @Index(columnList = "expenseDate,categoryId")})
public class LineItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long claimId;
    @Column(nullable = false) public LocalDate expenseDate;
    @Column(nullable = false) public Long categoryId;
    @Column(nullable = false, precision = 10, scale = 2) public BigDecimal amount;
    @Column(nullable = false, length = 100) public String merchant;
    public String description;
}
