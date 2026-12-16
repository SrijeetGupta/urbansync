package com.urbansync.controller;

import com.urbansync.dto.AiAnalysisResponse;
import com.urbansync.security.CustomUserDetails;
import com.urbansync.service.AiRoutingService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiRoutingService aiRoutingService;

    public AiController(AiRoutingService aiRoutingService) {
        this.aiRoutingService = aiRoutingService;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AiAnalysisResponse> analyzeUploadedImage(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "departmentId", required = false) String departmentId,
            @RequestParam(value = "departmentName", required = false) String departmentName,
            @RequestParam(value = "grievanceId", required = false) String grievanceId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        MultipartFile target = (file != null && !file.isEmpty()) ? file : image;
        String userId = principal != null ? principal.getId() : null;
        AiAnalysisResponse response = aiRoutingService.analyzeWithUpload(
                target,
                departmentId,
                departmentName,
                grievanceId,
                userId
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/analyze", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AiAnalysisResponse> analyzeExistingImage(
            @RequestBody AnalyzeImageRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        String userId = principal != null ? principal.getId() : null;
        AiAnalysisResponse response = aiRoutingService.analyzeExistingImage(
                request.imageId(),
                request.departmentId(),
                request.departmentName(),
                request.grievanceId(),
                userId
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs/{grievanceId}")
    public ResponseEntity<List<AiAnalysisResponse>> getLogsForGrievance(@PathVariable String grievanceId) {
        return ResponseEntity.ok(aiRoutingService.getLogsForGrievance(grievanceId));
    }

    public record AnalyzeImageRequest(
            String imageId,
            String departmentId,
            String departmentName,
            String grievanceId
    ) {}
}
