package com.epam.erms.service;

import static com.epam.erms.TestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.security.JwtService;
import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

/** EPMCDMETST-83596, 83597, 83598 */
@ExtendWith(MockitoExtension.class)
class AccessAndConfigurationTest {
    @Mock UserRepository users;
    @Mock ClaimRepository claims;
    @Mock CategoryRepository categories;
    @Mock PolicyConfigRepository configs;
    @Mock LineItemRepository items;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;
    @Mock AuditService audit;
    @Mock NotificationService notifications;

    @Test
    void deactivatedUserCannotLogIn() {
        User u = user(1, "a", null, Role.EMPLOYEE);
        u.active = false;
        when(users.findByUsername("a")).thenReturn(Optional.of(u));

        ApiException ex = assertThrows(ApiException.class,
                () -> new AuthService(users, encoder, jwt).login("a", "secret"));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        verifyNoInteractions(jwt);
    }

    @Test
    void circularReportingLineIsRejected() {
        User a = user(1, "a", null, Role.MANAGER);
        User b = user(2, "b", 1L, Role.MANAGER);
        when(users.findById(1L)).thenReturn(Optional.of(a));
        when(users.findById(2L)).thenReturn(Optional.of(b));
        UserService service = new UserService(users, claims, encoder, audit, notifications, Clock.systemUTC());
        var request = new UserService.UserRequest("a", null, "a@example.com", "A", "Test", null,
                Set.of(Role.MANAGER), 2L);

        assertThrows(ApiException.class, () -> service.update(caller(9, Role.ADMIN), 1L, request));

        assertNull(a.managerId);
        verifyNoInteractions(audit);
    }

    @Test
    void nonAdminCannotChangeCategory() {
        PolicyService service = new PolicyService(categories, configs, items, audit);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.delete(caller(1, Role.EMPLOYEE), 1L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(categories, never()).delete(any());
    }
}
