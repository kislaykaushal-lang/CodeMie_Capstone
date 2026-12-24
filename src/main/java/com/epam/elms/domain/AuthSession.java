package com.epam.elms.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "auth_session")
public class AuthSession {
    /** SHA-256 of the bearer token; the raw token is never stored. */
    @Id
    public String tokenHash;
    public Long employeeId;
    public Instant expiresAt;
}
