package com.epam.erms.security;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.Role;
import java.util.Arrays;
import java.util.Set;

public record CurrentUser(Long id, String username, Set<Role> roles) {
    public boolean has(Role role) {
        return roles.contains(role);
    }

    public void require(Role... anyOf) {
        if (Arrays.stream(anyOf).noneMatch(roles::contains)) {
            throw ApiException.forbidden();
        }
    }
}
