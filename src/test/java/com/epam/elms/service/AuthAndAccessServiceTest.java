package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.CurrentUser;
import com.epam.elms.common.ElmsProperties;
import com.epam.elms.domain.Employee;
import com.epam.elms.domain.Role;
import com.epam.elms.repository.AuthSessionRepository;
import com.epam.elms.repository.EmployeeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.*;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** EPMCDMETST-83512 (US-03), EPMCDMETST-83513 (US-04). */
@ExtendWith(MockitoExtension.class)
class AuthAndAccessServiceTest {
    @Mock EmployeeRepository employees;
    @Mock AuthSessionRepository sessions;
    @Mock PasswordEncoder encoder;

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private AuthService auth() {
        ElmsProperties properties = new ElmsProperties("UTC", new ElmsProperties.Security(60, 5, 15), null, null);
        return new AuthService(employees, sessions, encoder, properties,
                Clock.fixed(Instant.parse("2025-03-03T09:00:00Z"), ZoneOffset.UTC));
    }

    private Employee known() {
        Employee e = new Employee();
        e.id = 1L;
        e.role = Role.EMPLOYEE;
        e.passwordHash = "hash";
        when(employees.findIdByEmail("a@x.com")).thenReturn(Optional.of(1L));
        when(employees.lockById(1L)).thenReturn(Optional.of(e));
        return e;
    }

    @Test
    void validCredentialsIssueToken() {
        known();
        when(encoder.matches("right", "hash")).thenReturn(true);
        assertNotNull(auth().login("A@x.com", "right").token());
    }

    @Test
    void fifthFailureLocksAccount() {
        Employee e = known();
        e.failedAttempts = 4;
        ApiException failure = assertThrows(ApiException.class, () -> auth().login("a@x.com", "wrong"));
        assertEquals("INVALID_CREDENTIALS", failure.getCode());
        assertEquals(Instant.parse("2025-03-03T09:15:00Z"), e.lockedUntil);
        ApiException locked = assertThrows(ApiException.class, () -> auth().login("a@x.com", "wrong"));
        assertEquals("ACCOUNT_LOCKED", locked.getCode());
    }

    private AccessService as(Long id, Role role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CurrentUser(id, role), null, List.of()));
        return new AccessService(employees);
    }

    @Test
    void employeeCannotReadOthers() {
        AccessService access = as(1L, Role.EMPLOYEE);
        assertDoesNotThrow(() -> access.requireRead(1L));
        assertThrows(ApiException.class, () -> access.requireRead(2L));
    }

    @Test
    void managerReadsDirectReportsOnly() {
        AccessService access = as(5L, Role.MANAGER);
        when(employees.existsByIdAndManagerId(1L, 5L)).thenReturn(true);
        when(employees.existsByIdAndManagerId(2L, 5L)).thenReturn(false);
        assertDoesNotThrow(() -> access.requireRead(1L));
        assertThrows(ApiException.class, () -> access.requireRead(2L));
    }
}
