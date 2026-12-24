package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.common.CurrentUser;
import com.epam.elms.domain.Employee;
import com.epam.elms.domain.Role;
import com.epam.elms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import java.util.Set;
import java.util.stream.Collectors;

/** Data-ownership checks against the current direct reporting line. */
@Service
public class AccessService {
    private final EmployeeRepository employees;

    public AccessService(EmployeeRepository employees) {
        this.employees = employees;
    }

    public CurrentUser user() {
        CurrentUser user = CurrentUser.get();
        if (user == null) {
            throw ApiException.forbidden();
        }
        return user;
    }

    public void requireRead(Long employeeId) {
        CurrentUser user = user();
        boolean allowed = user.role() == Role.HR_ADMIN || user.id().equals(employeeId)
                || user.role() == Role.MANAGER && employees.existsByIdAndManagerId(employeeId, user.id());
        if (!allowed) {
            throw ApiException.forbidden();
        }
    }

    /** Employee ids visible to the user, or null when unrestricted (HR). */
    public Set<Long> visibleIds(boolean includeSelfForManager) {
        CurrentUser user = user();
        if (user.role() == Role.HR_ADMIN) {
            return null;
        }
        if (user.role() == Role.EMPLOYEE) {
            return Set.of(user.id());
        }
        Set<Long> ids = employees.findByManagerId(user.id()).stream().map((Employee e) -> e.id).collect(Collectors.toSet());
        if (includeSelfForManager) {
            ids.add(user.id());
        }
        return ids;
    }
}
