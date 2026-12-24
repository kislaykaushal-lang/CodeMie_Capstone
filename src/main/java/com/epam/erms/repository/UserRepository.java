package com.epam.erms.repository;

import com.epam.erms.domain.Role;
import com.epam.erms.domain.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    @Query("select u from User u join u.roles r where r = :role and u.active = true")
    List<User> findActiveByRole(@Param("role") Role role);
}
