package com.epam.erms.repository;

import com.epam.erms.domain.Category;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByNameIgnoreCase(String name);

    Optional<Category> findByCodeIgnoreCase(String code);
}
