package com.urbansync.repository;

import com.urbansync.entity.Contractor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractorRepository extends JpaRepository<Contractor, String> {
    boolean existsByEmailIgnoreCase(String email);
}
