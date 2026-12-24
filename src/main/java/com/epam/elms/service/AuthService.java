package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.CurrentUser;
import com.epam.elms.common.ElmsProperties;
import com.epam.elms.domain.AuthSession;
import com.epam.elms.domain.Employee;
import com.epam.elms.repository.AuthSessionRepository;
import com.epam.elms.repository.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {
    private final EmployeeRepository employees;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder encoder;
    private final ElmsProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public record LoginResult(String token, String role, Instant expiresAt) {
    }

    public AuthService(EmployeeRepository employees, AuthSessionRepository sessions, PasswordEncoder encoder,
                       ElmsProperties properties, Clock clock) {
        this.employees = employees;
        this.sessions = sessions;
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    /** noRollbackFor keeps the failure counter when the login is rejected. */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult login(String email, String password) {
        Employee employee = employees.findIdByEmail(email.trim().toLowerCase(Locale.ROOT))
                .flatMap(employees::lockById)
                .orElseThrow(AuthService::invalidCredentials);
        Instant now = clock.instant();
        if (employee.lockedUntil != null) {
            if (now.isBefore(employee.lockedUntil)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", "Account is temporarily locked");
            }
            employee.lockedUntil = null;
            employee.failedAttempts = 0;
        }
        if (!encoder.matches(password, employee.passwordHash)) {
            employee.failedAttempts++;
            if (employee.failedAttempts >= properties.security().maxFailedAttempts()) {
                employee.lockedUntil = now.plus(Duration.ofMinutes(properties.security().lockMinutes()));
            }
            throw invalidCredentials();
        }
        if (!employee.active) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", "Account is inactive");
        }
        employee.failedAttempts = 0;
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AuthSession session = new AuthSession();
        session.tokenHash = hash(token);
        session.employeeId = employee.id;
        session.expiresAt = now.plus(Duration.ofMinutes(properties.security().tokenTtlMinutes()));
        sessions.save(session);
        return new LoginResult(token, employee.role.name(), session.expiresAt);
    }

    @Transactional(readOnly = true)
    public Optional<CurrentUser> authenticate(String token) {
        Instant now = clock.instant();
        return sessions.findById(hash(token))
                .filter(s -> now.isBefore(s.expiresAt))
                .flatMap(s -> employees.findById(s.employeeId))
                .filter(e -> e.active && (e.lockedUntil == null || !now.isBefore(e.lockedUntil)))
                .map(e -> new CurrentUser(e.id, e.role));
    }

    @Transactional
    public void logout(String token) {
        sessions.findById(hash(token)).ifPresent(sessions::delete);
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
