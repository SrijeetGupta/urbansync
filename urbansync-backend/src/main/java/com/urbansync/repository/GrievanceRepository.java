package com.urbansync.repository;

import com.urbansync.entity.Grievance;
import com.urbansync.entity.GrievanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface GrievanceRepository extends JpaRepository<Grievance, String> {
    List<Grievance> findAllByOrderByCreatedAtDesc();
    List<Grievance> findByStatusOrderByCreatedAtDesc(GrievanceStatus status);
    List<Grievance> findByCitizenIdOrderByCreatedAtDesc(String citizenId);
    List<Grievance> findByDepartmentIdOrderByCreatedAtDesc(String departmentId);
    List<Grievance> findByDepartmentIdAndStatusOrderByCreatedAtDesc(String departmentId, GrievanceStatus status);
    long countByDepartmentIdAndStatusIn(String departmentId, Collection<GrievanceStatus> statuses);

    @Query("SELECT g.id FROM Grievance g WHERE g.id LIKE :prefix")
    List<String> findIdsByPrefix(@Param("prefix") String prefix);
}
