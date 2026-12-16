package com.urbansync.controller;

import com.urbansync.dto.GrievanceResponse;
import com.urbansync.entity.Grievance;
import com.urbansync.entity.GrievanceStatus;
import com.urbansync.repository.ContractorRepository;
import com.urbansync.repository.DepartmentRepository;
import com.urbansync.repository.GrievanceRepository;
import com.urbansync.service.GrievanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final GrievanceService grievanceService;
    private final GrievanceRepository grievanceRepository;
    private final DepartmentRepository departmentRepository;
    private final ContractorRepository contractorRepository;

    public AdminController(
            GrievanceService grievanceService,
            GrievanceRepository grievanceRepository,
            DepartmentRepository departmentRepository,
            ContractorRepository contractorRepository
    ) {
        this.grievanceService = grievanceService;
        this.grievanceRepository = grievanceRepository;
        this.departmentRepository = departmentRepository;
        this.contractorRepository = contractorRepository;
    }

    @GetMapping("/grievances")
    public ResponseEntity<List<GrievanceResponse>> getAllForAdmin(
            @RequestParam(value = "status", required = false) String status
    ) {
        return ResponseEntity.ok(grievanceService.getAllGrievances(status));
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> getStats() {
        List<Grievance> all = grievanceRepository.findAll();
        long pending = all.stream().filter(g -> g.getStatus() == GrievanceStatus.SUBMITTED).count();
        long active = all.stream()
                .filter(g -> g.getStatus() == GrievanceStatus.ACCEPTED || g.getStatus() == GrievanceStatus.IN_PROGRESS)
                .count();
        long resolved = all.stream().filter(g -> g.getStatus() == GrievanceStatus.RESOLVED).count();
        long rejected = all.stream().filter(g -> g.getStatus() == GrievanceStatus.DECLINED).count();

        return ResponseEntity.ok(new AdminStatsResponse(
                all.size(),
                pending,
                active,
                resolved,
                rejected,
                departmentRepository.count(),
                contractorRepository.count()
        ));
    }

    public record AdminStatsResponse(
            long totalFiled,
            long pendingReview,
            long activeRepairs,
            long resolved,
            long rejected,
            long departmentsCount,
            long contractorsCount
    ) {}
}
