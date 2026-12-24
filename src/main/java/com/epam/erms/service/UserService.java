package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.common.PageResponse;
import com.epam.erms.domain.*;
import com.epam.erms.repository.ClaimRepository;
import com.epam.erms.repository.UserRepository;
import com.epam.erms.security.CurrentUser;
import jakarta.validation.constraints.*;
import java.time.Clock;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {
    public record UserRequest(@NotBlank @Size(max = 50) String username, @Size(min = 8, max = 72) String password,
            @NotBlank @Email @Size(max = 100) String email, @NotBlank @Size(max = 50) String firstName,
            @NotBlank @Size(max = 50) String lastName, @Size(max = 50) String department,
            @NotEmpty Set<Role> roles, Long managerId) {
    }

    public record UserView(Long id, String username, String email, String firstName, String lastName,
            String department, boolean active, Set<Role> roles, Long managerId) {
        static UserView of(User u) {
            return new UserView(u.id, u.username, u.email, u.firstName, u.lastName, u.department, u.active,
                    Set.copyOf(u.roles), u.managerId);
        }
    }

    private final UserRepository users;
    private final ClaimRepository claims;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public UserService(UserRepository users, ClaimRepository claims, PasswordEncoder encoder, AuditService audit,
            NotificationService notifications, Clock clock) {
        this.users = users;
        this.claims = claims;
        this.encoder = encoder;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    public UserView create(CurrentUser me, UserRequest r) {
        me.require(Role.ADMIN);
        if (r.password() == null) {
            throw ApiException.badRequest("password is required");
        }
        if (users.existsByUsernameIgnoreCase(r.username())) {
            throw ApiException.conflict("Username already exists");
        }
        checkManager(null, r.managerId());
        User u = new User();
        u.username = r.username();
        u.passwordHash = encoder.encode(r.password());
        u.createdAt = clock.instant();
        apply(u, r);
        users.save(u);
        audit.record(me, Role.ADMIN, "USER", u.id, "CREATE", null, describe(u), null);
        return UserView.of(u);
    }

    public UserView update(CurrentUser me, Long id, UserRequest r) {
        me.require(Role.ADMIN);
        User u = find(id);
        if (!u.username.equals(r.username())) {
            throw ApiException.badRequest("username cannot be changed");
        }
        boolean managerChanged = !Objects.equals(u.managerId, r.managerId());
        if (managerChanged) {
            checkManager(id, r.managerId());
        }
        String before = describe(u);
        apply(u, r);
        if (r.password() != null) {
            u.passwordHash = encoder.encode(r.password());
        }
        audit.record(me, Role.ADMIN, "USER", u.id, "UPDATE", before, describe(u), null);
        if (managerChanged) {
            reassignPending(me, u);
        }
        return UserView.of(u);
    }

    public UserView deactivate(CurrentUser me, Long id) {
        me.require(Role.ADMIN);
        User u = find(id);
        String before = describe(u);
        u.active = false;
        audit.record(me, Role.ADMIN, "USER", u.id, "DEACTIVATE", before, describe(u), null);
        return UserView.of(u);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserView> list(CurrentUser me, int page, int size) {
        me.require(Role.ADMIN);
        return PageResponse.of(users.findAll(PageResponse.request(page, size)), UserView::of);
    }

    private void reassignPending(CurrentUser me, User employee) {
        for (Claim claim : claims.findByOwnerIdAndStatus(employee.id, ClaimStatus.SUBMITTED)) {
            String before = "assignedManagerId=" + claim.assignedManagerId;
            claim.assignedManagerId = employee.managerId;
            claim.updatedAt = clock.instant();
            audit.record(me, Role.ADMIN, "CLAIM", claim.id, "REASSIGN", before,
                    "assignedManagerId=" + claim.assignedManagerId, null);
            notifications.notify(claim.assignedManagerId, claim, "assigned to you for review");
        }
    }

    private void checkManager(Long userId, Long managerId) {
        if (managerId == null) {
            return;
        }
        User manager = users.findById(managerId).orElseThrow(() -> ApiException.badRequest("Manager not found"));
        if (!manager.active || !manager.roles.contains(Role.MANAGER)) {
            throw ApiException.badRequest("Manager must be an active user with the MANAGER role");
        }
        Set<Long> seen = new HashSet<>();
        Long current = managerId;
        while (current != null && seen.add(current)) {
            if (current.equals(userId)) {
                throw ApiException.badRequest("Self or circular reporting line");
            }
            current = users.findById(current).map(x -> x.managerId).orElse(null);
        }
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }

    private void apply(User u, UserRequest r) {
        u.email = r.email();
        u.firstName = r.firstName();
        u.lastName = r.lastName();
        u.department = r.department();
        u.roles = new HashSet<>(r.roles());
        u.managerId = r.managerId();
    }

    private String describe(User u) {
        return "username=" + u.username + ", roles=" + u.roles + ", department=" + u.department + ", managerId="
                + u.managerId + ", active=" + u.active;
    }
}
