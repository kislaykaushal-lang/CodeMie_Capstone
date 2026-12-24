package com.epam.elms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "balance", uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "leave_type_id", "leave_year"}))
public class Balance extends BaseEntity {
    @Column(name = "employee_id")
    public Long employeeId;
    @Column(name = "leave_type_id")
    public Long leaveTypeId;
    @Column(name = "leave_year")
    public int year;
    public BigDecimal entitled = BigDecimal.ZERO;
    public BigDecimal accrued = BigDecimal.ZERO;
    public BigDecimal carriedForward = BigDecimal.ZERO;
    public BigDecimal adjustment = BigDecimal.ZERO;
    @Column(name = "used_days")
    public BigDecimal used = BigDecimal.ZERO;
    @Column(name = "pending_days")
    public BigDecimal pending = BigDecimal.ZERO;
    /** Markers that make allocation, accrual and carry-forward idempotent. */
    public boolean allocated;
    public int lastAccruedMonth;
    public boolean carryForwardDone;
    @Version
    public long version;

    public BigDecimal getAvailable() {
        return entitled.add(accrued).add(carriedForward).add(adjustment).subtract(used).subtract(pending);
    }
}
