package com.epam.erms.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true, length = 50) public String username;
    @Column(nullable = false) public String passwordHash;
    @Column(nullable = false, length = 100) public String email;
    @Column(nullable = false, length = 50) public String firstName;
    @Column(nullable = false, length = 50) public String lastName;
    @Column(length = 50) public String department;
    public boolean active = true;
    public Long managerId;
    @Column(nullable = false) public Instant createdAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    public Set<Role> roles = new HashSet<>();
}
