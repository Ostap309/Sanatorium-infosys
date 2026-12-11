package com.sanatorium.infosys.repository;

import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmail(String email);

    List<Employee> findByRole(Role role);

    boolean existsByEmail(String email);

    long countByRole(Role role);

    long countByActive(boolean active);
}
