package com.epam.erms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true, length = 50) public String name;
    @Column(nullable = false, unique = true, length = 20) public String code;
    @Column(nullable = false, precision = 10, scale = 2) public BigDecimal perItemLimit;
    public boolean active = true;
}
