package com.epam.erms.security;

import com.epam.erms.domain.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private static final String ISSUER = "erms";

    private final SecretKey key;
    private final Duration expiry;
    private final Clock clock;

    public JwtService(@Value("${erms.jwt.secret:}") String secret, @Value("${erms.jwt.expiry:8h}") Duration expiry,
            Clock clock) {
        this.key = secret.isBlank() ? Jwts.SIG.HS256.key().build()
                : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiry = expiry;
        this.clock = clock;
    }

    public String issue(User user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(user.id))
                .issuer(ISSUER)
                .claim("username", user.username)
                .claim("roles", user.roles.stream().map(Enum::name).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiry)))
                .signWith(key)
                .compact();
    }

    /** Returns the user id; throws JwtException for expired or tampered tokens. */
    public Long verify(String token) {
        return Long.valueOf(Jwts.parser().verifyWith(key).requireIssuer(ISSUER)
                .clock(() -> Date.from(clock.instant()))
                .build().parseSignedClaims(token).getPayload().getSubject());
    }
}
