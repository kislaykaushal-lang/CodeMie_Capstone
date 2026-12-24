package com.epam.elms.repository;

import com.epam.elms.domain.Employee;
import com.epam.elms.domain.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    Optional<Employee> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);
    boolean existsByIdAndManagerId(Long id, Long managerId);
    boolean existsByDepartmentIdAndActiveTrue(Long departmentId);
    boolean existsByManagerIdAndActiveTrue(Long managerId);
    List<Employee> findByManagerId(Long managerId);
    List<Employee> findByDepartmentId(Long departmentId);
    List<Employee> findByActiveTrue();
    List<Employee> findByRoleAndActiveTrue(Role role);

    /** Serialises all leave and balance changes of one employee. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> lockById(Long id);
}
