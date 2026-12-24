package com.epam.erms.service;

import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds test users and reference data. */
@Component
@ConditionalOnProperty(name = "erms.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final PolicyConfigRepository configs;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String password;

    public DataSeeder(UserRepository users, CategoryRepository categories, PolicyConfigRepository configs,
            PasswordEncoder encoder, Clock clock, @Value("${erms.seed.password}") String password) {
        this.users = users;
        this.categories = categories;
        this.configs = configs;
        this.encoder = encoder;
        this.clock = clock;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        Long manager = user("manager", null, Role.MANAGER, Role.EMPLOYEE);
        user("employee", manager, Role.EMPLOYEE);
        user("finance", manager, Role.FINANCE);
        user("finance2", manager, Role.FINANCE);
        user("admin", manager, Role.ADMIN);
        user("auditor", null, Role.AUDITOR);
        category("Meals", "MEALS", "75.00");
        category("Lodging", "LODGING", "250.00");
        category("Travel", "TRAVEL", "1500.00");
        category("Office Supplies", "OFFICE", "200.00");
        category("Other", "OTHER", "100.00");
        configs.save(new PolicyConfig());
    }

    private Long user(String name, Long managerId, Role... roles) {
        User u = new User();
        u.username = name;
        u.passwordHash = encoder.encode(password);
        u.email = name + "@example.com";
        u.firstName = name;
        u.lastName = "Test";
        u.department = "General";
        u.managerId = managerId;
        u.createdAt = clock.instant();
        u.roles.addAll(Set.of(roles));
        return users.save(u).id;
    }

    private void category(String name, String code, String limit) {
        Category c = new Category();
        c.name = name;
        c.code = code;
        c.perItemLimit = new BigDecimal(limit);
        categories.save(c);
    }
}
