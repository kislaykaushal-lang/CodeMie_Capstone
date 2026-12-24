package com.epam.erms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class PolicyConfig {
    public static final Long SINGLETON_ID = 1L;

    @Id public Long id = SINGLETON_ID;
    @Column(nullable = false, precision = 10, scale = 2) public BigDecimal receiptThreshold = new BigDecimal("25.00");
    public int submissionWindowDays = 90;
}
