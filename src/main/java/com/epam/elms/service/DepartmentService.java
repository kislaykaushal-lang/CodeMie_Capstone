package com.epam.elms.service;

import com.epam.elms.common.ApiException;
import com.epam.elms.domain.Department;
import com.epam.elms.repository.DepartmentRepository;
import com.epam.elms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class DepartmentService {
    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final AuditService audit;

    public DepartmentService(DepartmentRepository departments, EmployeeRepository employees, AuditService audit) {
        this.departments = departments;
        this.employees = employees;
        this.audit = audit;
    }

    public Department create(String name) {
        requireUnique(name);
        Department department = new Department();
        department.name = name.trim();
        departments.save(department);
        audit.record("CREATE_DEPARTMENT", "Department", department.id, null, department);
        return department;
    }

    public Department update(Long id, String name) {
        Department department = get(id);
        if (!department.name.equalsIgnoreCase(name.trim())) {
            requireUnique(name);
        }
        String old = audit.snapshot(department);
        department.name = name.trim();
        audit.record("UPDATE_DEPARTMENT", "Department", id, old, department);
        return department;
    }

    public void deactivate(Long id) {
        Department department = get(id);
        if (employees.existsByDepartmentIdAndActiveTrue(id)) {
            throw ApiException.conflict("DEPARTMENT_IN_USE", "Department has active employees");
        }
        String old = audit.snapshot(department);
        department.active = false;
        audit.record("DEACTIVATE_DEPARTMENT", "Department", id, old, department);
    }

    @Transactional(readOnly = true)
    public Department get(Long id) {
        return departments.findById(id).orElseThrow(() -> ApiException.notFound("Department"));
    }

    @Transactional(readOnly = true)
    public List<Department> list(Boolean active) {
        return departments.findAll().stream().filter(d -> active == null || d.active == active).toList();
    }

    private void requireUnique(String name) {
        if (departments.existsByNameIgnoreCase(name.trim())) {
            throw ApiException.conflict("DUPLICATE_DEPARTMENT", "Department name already exists");
        }
    }
}
