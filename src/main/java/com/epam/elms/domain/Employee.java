package com.epam.elms.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "employee")
public class Employee extends BaseEntity {
    @Column(nullable = false, unique = true, length = 50)
    public String employeeCode;
    public String firstName;
    public String lastName;
    /** Stored lower-case so uniqueness is case-insensitive. */
    @Column(nullable = false, unique = true)
    public String email;
    @JsonIgnore
    public String passwordHash;
    @Enumerated(EnumType.STRING)
    public Role role;
    public LocalDate joiningDate;
    public Long departmentId;
    public Long managerId;
    public boolean active = true;
    @JsonIgnore
    public int failedAttempts;
    @JsonIgnore
    public Instant lockedUntil;
}
