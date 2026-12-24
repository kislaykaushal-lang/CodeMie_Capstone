package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Employee;
import com.epam.elms.domain.Role;
import com.epam.elms.repository.DepartmentRepository;
import com.epam.elms.repository.EmployeeRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional
public class EmployeeService {
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final PasswordEncoder encoder;
    private final AccrualService accrual;
    private final LeaveRequestService leaveRequests;
    private final AuditService audit;

    public record EmployeeRequest(
            @NotBlank @Size(max = 50) String employeeCode,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(min = 8, max = 72) String password,
            @NotNull Role role,
            @NotNull LocalDate joiningDate,
            @NotNull Long departmentId,
            Long managerId) {
    }

    public EmployeeService(EmployeeRepository employees, DepartmentRepository departments, PasswordEncoder encoder,
                           AccrualService accrual, LeaveRequestService leaveRequests, AuditService audit) {
        this.employees = employees;
        this.departments = departments;
        this.encoder = encoder;
        this.accrual = accrual;
        this.leaveRequests = leaveRequests;
        this.audit = audit;
    }

    public Employee create(EmployeeRequest data) {
        if (data.password() == null || data.password().isBlank()) {
            throw ApiException.badRequest("INVALID_REQUEST", "Invalid fields: password");
        }
        if (employees.existsByEmployeeCodeIgnoreCase(data.employeeCode())) {
            throw ApiException.conflict("DUPLICATE_EMPLOYEE_CODE", "Employee code already exists");
        }
        if (employees.existsByEmail(normalise(data.email()))) {
            throw duplicateEmail();
        }
        Employee employee = new Employee();
        apply(employee, data);
        employees.save(employee);
        audit.record("CREATE_EMPLOYEE", "Employee", employee.id, null, employee);
        accrual.allocateNewEmployee(employee);
        return employee;
    }

    public Employee update(Long id, EmployeeRequest data) {
        Employee employee = employees.lockById(id).orElseThrow(() -> ApiException.notFound("Employee"));
        if (!employee.employeeCode.equalsIgnoreCase(data.employeeCode())
                && employees.existsByEmployeeCodeIgnoreCase(data.employeeCode())) {
            throw ApiException.conflict("DUPLICATE_EMPLOYEE_CODE", "Employee code already exists");
        }
        if (!employee.email.equals(normalise(data.email())) && employees.existsByEmail(normalise(data.email()))) {
            throw duplicateEmail();
        }
        String old = audit.snapshot(employee);
        apply(employee, data);
        audit.record("UPDATE_EMPLOYEE", "Employee", id, old, employee);
        return employee;
    }

    public void deactivate(Long id) {
        Employee employee = employees.lockById(id).orElseThrow(() -> ApiException.notFound("Employee"));
        if (!employee.active) {
            throw ApiException.conflict("ALREADY_INACTIVE", "Employee is already inactive");
        }
        String old = audit.snapshot(employee);
        employee.active = false;
        audit.record("DEACTIVATE_EMPLOYEE", "Employee", id, old, employee);
        leaveRequests.cancelAllPending(id);
    }

    @Transactional(readOnly = true)
    public Employee get(Long id) {
        return employees.findById(id).orElseThrow(() -> ApiException.notFound("Employee"));
    }

    @Transactional(readOnly = true)
    public Page<Employee> list(Long departmentId, Boolean active, Pageable pageable) {
        return employees.findAll((root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (departmentId != null) where.add(cb.equal(root.get("departmentId"), departmentId));
            if (active != null) where.add(cb.equal(root.get("active"), active));
            return cb.and(where.toArray(new Predicate[0]));
        }, pageable);
    }

    @Transactional(readOnly = true)
    public List<Employee> directReports(Long managerId) {
        return employees.findByManagerId(managerId);
    }

    private void apply(Employee employee, EmployeeRequest data) {
        if (departments.findById(data.departmentId()).filter(d -> d.active).isEmpty()) {
            throw ApiException.badRequest("INVALID_DEPARTMENT", "Department does not exist or is inactive");
        }
        if (data.managerId() != null && !Objects.equals(data.managerId(), employee.managerId)) {
            validateManager(employee.id, data.managerId());
        }
        employee.employeeCode = data.employeeCode().trim();
        employee.firstName = data.firstName();
        employee.lastName = data.lastName();
        employee.email = normalise(data.email());
        if (data.password() != null && !data.password().isBlank()) {
            employee.passwordHash = encoder.encode(data.password());
        }
        employee.role = data.role();
        employee.joiningDate = data.joiningDate();
        employee.departmentId = data.departmentId();
        // Approver is resolved from this field, so pending requests follow a reassignment.
        employee.managerId = data.managerId();
    }

    private void validateManager(Long employeeId, Long managerId) {
        if (managerId.equals(employeeId)) {
            throw ApiException.badRequest("SELF_REPORTING", "An employee cannot report to themselves");
        }
        Employee manager = employees.findById(managerId)
                .filter(m -> m.active && (m.role == Role.MANAGER || m.role == Role.HR_ADMIN))
                .orElseThrow(() -> ApiException.badRequest("INVALID_MANAGER",
                        "Manager must be active with role MANAGER or HR_ADMIN"));
        Set<Long> visited = new HashSet<>();
        Long current = manager.managerId;
        while (current != null && visited.add(current)) {
            if (current.equals(employeeId)) {
                throw ApiException.badRequest("CIRCULAR_REPORTING", "Reporting line would become circular");
            }
            current = employees.findById(current).map(e -> e.managerId).orElse(null);
        }
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException duplicateEmail() {
        return ApiException.conflict("DUPLICATE_EMAIL", "Email already exists");
    }
}
