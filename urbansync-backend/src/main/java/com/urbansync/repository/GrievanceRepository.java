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
    List<Grievance> findByCitizen_IdOrderByCreatedAtDesc(String citizenId);
    List<Grievance> findByDepartment_IdOrderByCreatedAtDesc(String departmentId);
    List<Grievance> findByDepartment_IdAndStatusOrderByCreatedAtDesc(String departmentId, GrievanceStatus status);
    long countByDepartment_IdAndStatusIn(String departmentId, Collection<GrievanceStatus> statuses);
    boolean existsByDepartment_Id(String departmentId);

    @Query("SELECT g.id FROM Grievance g WHERE g.id LIKE :prefix")
    List<String> findIdsByPrefix(@Param("prefix") String prefix);
}
