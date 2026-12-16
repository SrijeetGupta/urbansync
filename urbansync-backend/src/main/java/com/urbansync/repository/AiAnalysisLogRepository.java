package com.urbansync.repository;

import com.urbansync.entity.AiAnalysisLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiAnalysisLogRepository extends JpaRepository<AiAnalysisLog, String> {
    List<AiAnalysisLog> findByGrievanceIdOrderByCreatedAtDesc(String grievanceId);
    void deleteByDepartment_Id(String departmentId);
}
