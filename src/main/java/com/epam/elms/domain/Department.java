package com.epam.elms.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "department")
public class Department extends BaseEntity {
    @Column(nullable = false, unique = true, length = 100)
    public String name;
    public boolean active = true;
}
