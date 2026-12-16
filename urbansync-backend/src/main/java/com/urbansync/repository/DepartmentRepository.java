package com.urbansync.repository;

import com.urbansync.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, String> {
    Optional<Department> findByNameIgnoreCase(String name);
    Optional<Department> findByCodeIgnoreCase(String code);
    Optional<Department> findFirstByPrimaryRoadsTrue();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByEmailIgnoreCase(String email);
}
