package com.epam.erms.repository;

import com.epam.erms.domain.PolicyConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyConfigRepository extends JpaRepository<PolicyConfig, Long> {
}
