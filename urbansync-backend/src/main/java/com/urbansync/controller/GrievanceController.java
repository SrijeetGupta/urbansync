package com.urbansync.controller;

import com.urbansync.dto.*;
import com.urbansync.entity.Role;
import com.urbansync.security.CustomUserDetails;
import com.urbansync.service.AiRoutingService;
import com.urbansync.service.GrievanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/grievances")
public class GrievanceController {

    private final GrievanceService grievanceService;
    private final AiRoutingService aiRoutingService;

    public GrievanceController(GrievanceService grievanceService, AiRoutingService aiRoutingService) {
        this.grievanceService = grievanceService;
        this.aiRoutingService = aiRoutingService;
    }

    @GetMapping("/feed")
    public ResponseEntity<List<GrievanceResponse>> getPublicFeed() {
        return ResponseEntity.ok(grievanceService.getPublicFeed());
    }

    @GetMapping("/track/{id}")
    public ResponseEntity<GrievanceResponse> trackGrievance(@PathVariable String id) {
        return ResponseEntity.ok(grievanceService.trackById(id));
    }

    @GetMapping("/my")
    public ResponseEntity<List<GrievanceResponse>> getMyGrievances(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(grievanceService.getCitizenGrievances(principal.getId()));
    }

    @GetMapping
    public ResponseEntity<List<GrievanceResponse>> getAllGrievances(
            @RequestParam(value = "status", required = false) String status,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        String scopedDeptId = (principal != null && principal.getRole() == Role.DEPARTMENT)
                ? principal.getDepartmentId()
                : null;
        return ResponseEntity.ok(grievanceService.getGrievancesForDepartment(scopedDeptId, status));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GrievanceResponse> createGrievanceMultipart(
            @RequestParam(value = "departmentId", required = false) String departmentId,
            @RequestParam(value = "departmentName", required = false) String departmentName,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam("location") String location,
            @RequestParam(value = "landmark", required = false) String landmark,
            @RequestParam(value = "coordinates", required = false) String coordinates,
            @RequestParam("description") String description,
            @RequestParam(value = "beforeImageId", required = false) String beforeImageId,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        if (location == null || location.isBlank() || description == null || description.isBlank()) {
            throw new IllegalArgumentException("Location and description are required.");
        }
        MultipartFile targetImage = (image != null && !image.isEmpty()) ? image : file;
        CreateGrievanceRequest request = new CreateGrievanceRequest(
                departmentId,
                departmentName,
                category,
                location,
                landmark,
                coordinates,
                description,
                beforeImageId
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(grievanceService.createGrievance(principal.getId(), request, targetImage));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<GrievanceResponse> createGrievanceJson(
            @Valid @RequestBody CreateGrievanceRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(grievanceService.createGrievance(principal.getId(), request, null));
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<AiAnalysisResponse> analyzeGrievanceImage(
            @PathVariable String id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(aiRoutingService.analyzeGrievance(id, principal.getId()));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<GrievanceResponse> acceptGrievance(
            @PathVariable String id,
            @Valid @RequestBody AcceptGrievanceRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(
                grievanceService.acceptAndAssignContractor(
                        id,
                        principal.getDepartmentId(),
                        request.contractorId(),
                        request.remark()
                )
        );
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<GrievanceResponse> rejectGrievance(
            @PathVariable String id,
            @Valid @RequestBody RemarkRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(grievanceService.rejectGrievance(id, principal.getDepartmentId(), request.remark()));
    }

    @PostMapping("/{id}/in-progress")
    public ResponseEntity<GrievanceResponse> markInProgress(
            @PathVariable String id,
            @Valid @RequestBody RemarkRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(grievanceService.markInProgress(id, principal.getDepartmentId(), request.remark()));
    }

    @PostMapping(value = "/{id}/resolve", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GrievanceResponse> resolveGrievanceMultipart(
            @PathVariable String id,
            @RequestParam(value = "remark", required = false) String remark,
            @RequestParam(value = "resolutionImageId", required = false) String resolutionImageId,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        MultipartFile targetImage = (image != null && !image.isEmpty()) ? image : file;
        return ResponseEntity.ok(
                grievanceService.resolveGrievance(
                        id,
                        principal.getId(),
                        principal.getDepartmentId(),
                        targetImage,
                        resolutionImageId,
                        remark
                )
        );
    }

    @PostMapping(value = "/{id}/resolve", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<GrievanceResponse> resolveGrievanceJson(
            @PathVariable String id,
            @RequestBody(required = false) ResolveGrievanceRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        String remark = request != null ? request.remark() : null;
        String resolutionImageId = request != null ? request.resolutionImageId() : null;
        return ResponseEntity.ok(
                grievanceService.resolveGrievance(
                        id,
                        principal.getId(),
                        principal.getDepartmentId(),
                        null,
                        resolutionImageId,
                        remark
                )
        );
    }
}
