package com.epam.elms.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "holiday")
public class Holiday extends BaseEntity {
    @Column(name = "holiday_date", nullable = false, unique = true)
    public LocalDate date;
    public String name;
}
