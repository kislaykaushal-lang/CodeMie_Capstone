package com.epam.elms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "leave_type")
public class LeaveType extends BaseEntity {
    @Column(nullable = false, unique = true, length = 50)
    public String name;
    public boolean paid;
    public boolean balanceControlled;
    public BigDecimal annualEntitlement;
    @Enumerated(EnumType.STRING)
    public AccrualMethod accrualMethod;
    public BigDecimal carryForwardLimit;
    public Integer maxConsecutiveDays;
    public int minNoticeDays;
    public int backdatingWindowDays;
    public boolean active = true;
}
