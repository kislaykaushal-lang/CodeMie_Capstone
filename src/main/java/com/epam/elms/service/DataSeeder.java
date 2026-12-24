package com.epam.elms.service;

import com.epam.elms.common.ElmsProperties;
import com.epam.elms.domain.Department;
import com.epam.elms.domain.Role;
import com.epam.elms.repository.DepartmentRepository;
import com.epam.elms.repository.EmployeeRepository;
import com.epam.elms.repository.LeaveTypeRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDate;

@Component
public class DataSeeder implements ApplicationRunner {
    private final ElmsProperties properties;
    private final LeaveTypeRepository leaveTypes;
    private final LeaveTypeService leaveTypeService;
    private final DepartmentRepository departments;
    private final DepartmentService departmentService;
    private final EmployeeRepository employees;
    private final EmployeeService employeeService;
    private final Clock clock;

    public DataSeeder(ElmsProperties properties, LeaveTypeRepository leaveTypes, LeaveTypeService leaveTypeService,
                      DepartmentRepository departments, DepartmentService departmentService,
                      EmployeeRepository employees, EmployeeService employeeService, Clock clock) {
        this.properties = properties;
        this.leaveTypes = leaveTypes;
        this.leaveTypeService = leaveTypeService;
        this.departments = departments;
        this.departmentService = departmentService;
        this.employees = employees;
        this.employeeService = employeeService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (leaveTypes.count() == 0) {
            properties.seed().leaveTypes().forEach(leaveTypeService::create);
        }
        String password = properties.bootstrap().adminPassword();
        if (employees.count() == 0 && password != null && !password.isBlank()) {
            Department hr = departments.count() == 0
                    ? departmentService.create("Human Resources") : departments.findAll().get(0);
            employeeService.create(new EmployeeService.EmployeeRequest("HR-0001", "HR", "Administrator",
                    properties.bootstrap().adminEmail(), password, Role.HR_ADMIN, LocalDate.now(clock), hr.id, null));
        }
    }
}
