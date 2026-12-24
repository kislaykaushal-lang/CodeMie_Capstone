package com.epam.elms.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "leave_request", indexes = {@Index(columnList = "employeeId"), @Index(columnList = "status"), @Index(columnList = "startDate")})
public class LeaveRequest extends BaseEntity {
    public Long employeeId;
    public Long leaveTypeId;
    public LocalDate startDate;
    public LocalDate endDate;
    public int chargeableDays;
    @Column(length = 500)
    public String reason;
    @Enumerated(EnumType.STRING)
    public RequestStatus status;
    /** Whether days were reserved, independent of later policy changes. */
    public boolean balanceReserved;
    public Long approverId;
    @Column(length = 500)
    public String approverComment;
    public Instant decidedAt;
    @Version
    public long version;
}
