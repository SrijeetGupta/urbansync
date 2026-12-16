package com.urbansync.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.urbansync.dto.AiAnalysisResponse;
import com.urbansync.dto.AiPredictionResult;
import com.urbansync.entity.AiAnalysisLog;
import com.urbansync.entity.AiStatus;
import com.urbansync.entity.Department;
import com.urbansync.entity.Grievance;
import com.urbansync.entity.ImagePurpose;
import com.urbansync.entity.StoredImage;
import com.urbansync.exception.BadRequestException;
import com.urbansync.exception.ResourceNotFoundException;
import com.urbansync.repository.AiAnalysisLogRepository;
import com.urbansync.repository.DepartmentRepository;
import com.urbansync.repository.GrievanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AiRoutingService {

    private final LocalImageStorageService imageStorageService;
    private final PotholeAiGateway potholeAiGateway;
    private final AiAnalysisLogRepository aiLogRepository;
    private final DepartmentRepository departmentRepository;
    private final GrievanceRepository grievanceRepository;
    private final ObjectMapper objectMapper;

    public AiRoutingService(
            LocalImageStorageService imageStorageService,
            PotholeAiGateway potholeAiGateway,
            AiAnalysisLogRepository aiLogRepository,
            DepartmentRepository departmentRepository,
            GrievanceRepository grievanceRepository,
            ObjectMapper objectMapper
    ) {
        this.imageStorageService = imageStorageService;
        this.potholeAiGateway = potholeAiGateway;
        this.aiLogRepository = aiLogRepository;
        this.departmentRepository = departmentRepository;
        this.grievanceRepository = grievanceRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Evaluates a locally stored image for the given department.
     * AI module is invoked ONLY when the department is the Pothole department.
     * For any other department, returns a direct informative message without calling the AI module.
     */
    @Transactional
    public AiAnalysisLog evaluateStoredImage(
            StoredImage image,
            Department department,
            String grievanceId,
            String requestedByUserId
    ) {
        AiAnalysisLog log = new AiAnalysisLog();
        log.setId("AI-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT));
        log.setImageId(image.getId());
        log.setGrievanceId(grievanceId);
        log.setDepartmentId(department.getId());
        log.setDepartmentName(department.getName());
        log.setRequestedByUserId(requestedByUserId);

        if (!isPotholeDepartment(department)) {
            log.setAiInvoked(false);
            log.setStatus(AiStatus.SKIPPED_NON_POTHOLE_DEPARTMENT);
            log.setMessage(buildNonPotholeDepartmentMessage(department));
            return aiLogRepository.save(log);
        }

        byte[] imageBytes = imageStorageService.readImageBytes(image);
        log.setAiInvoked(true);

        try {
            AiPredictionResult prediction = potholeAiGateway.predict(
                    imageBytes,
                    image.getStoredFilename(),
                    image.getContentType()
            );

            log.setStatus(AiStatus.COMPLETED);
            log.setScore(prediction.score());
            log.setSeverityLevel(prediction.level());
            log.setPotholeCount(prediction.count());
            log.setMessage(String.format(
                    "AI pothole assessment completed: Severity %s (Score: %d/100, Potholes detected: %d).",
                    prediction.level(),
                    prediction.score(),
                    prediction.count()
            ));
            log.setRawResponse(serializeResult(prediction));
        } catch (Exception ex) {
            log.setStatus(AiStatus.FAILED);
            log.setMessage("Image saved locally with ID " + image.getId()
                    + ", but the Pothole AI module is currently unavailable: " + ex.getMessage());
        }

        return aiLogRepository.save(log);
    }

    @Transactional
    public AiAnalysisResponse analyzeWithUpload(
            MultipartFile file,
            String departmentId,
            String departmentName,
            String grievanceId,
            String userId
    ) {
        Department department = resolveDepartment(departmentId, departmentName);
        StoredImage storedImage = imageStorageService.store(file, ImagePurpose.AI_INSPECTION, userId);
        AiAnalysisLog log = evaluateStoredImage(storedImage, department, grievanceId, userId);

        if (grievanceId != null && !grievanceId.isBlank()) {
            attachLogToGrievance(grievanceId.trim(), storedImage, log);
        }

        return AiAnalysisResponse.from(log);
    }

    @Transactional
    public AiAnalysisResponse analyzeExistingImage(
            String imageId,
            String departmentId,
            String departmentName,
            String grievanceId,
            String userId
    ) {
        if (imageId == null || imageId.isBlank()) {
            throw new BadRequestException("imageId is required.");
        }
        Department department = resolveDepartment(departmentId, departmentName);
        StoredImage storedImage = imageStorageService.getMetadata(imageId.trim());
        AiAnalysisLog log = evaluateStoredImage(storedImage, department, grievanceId, userId);

        if (grievanceId != null && !grievanceId.isBlank()) {
            attachLogToGrievance(grievanceId.trim(), storedImage, log);
        }

        return AiAnalysisResponse.from(log);
    }

    @Transactional
    public AiAnalysisResponse analyzeGrievance(String grievanceId, String userId) {
        Grievance grievance = grievanceRepository.findById(grievanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance not found: " + grievanceId));

        Department department = departmentRepository.findById(grievance.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + grievance.getDepartmentId()));

        if (grievance.getBeforeImageId() == null || grievance.getBeforeImageId().isBlank()) {
            throw new BadRequestException("This grievance does not have a locally uploaded image to analyze.");
        }

        StoredImage storedImage = imageStorageService.getMetadata(grievance.getBeforeImageId());
        AiAnalysisLog log = evaluateStoredImage(storedImage, department, grievance.getId(), userId);
        applyAiLogToGrievance(grievance, log);
        grievanceRepository.save(grievance);

        return AiAnalysisResponse.from(log);
    }

    public List<AiAnalysisResponse> getLogsForGrievance(String grievanceId) {
        return aiLogRepository.findByGrievanceIdOrderByCreatedAtDesc(grievanceId).stream()
                .map(AiAnalysisResponse::from)
                .toList();
    }

    public boolean isPotholeDepartment(Department department) {
        return department != null && department.isAiEnabled();
    }

    public String buildNonPotholeDepartmentMessage(Department department) {
        return "AI pothole detection is only enabled for the Pothole department (Roads & Pothole Maintenance Division). "
                + "For department '" + department.getName()
                + "', your submission was handled directly without sending the image to the AI module.";
    }

    public void applyAiLogToGrievance(Grievance grievance, AiAnalysisLog log) {
        grievance.setAiEvaluated(log.getStatus() == AiStatus.COMPLETED);
        grievance.setAiStatus(log.getStatus());
        grievance.setAiScore(log.getScore());
        grievance.setAiSeverityLevel(log.getSeverityLevel());
        grievance.setAiPotholeCount(log.getPotholeCount());
        grievance.setAiMessage(log.getMessage());
        grievance.setAiRawResponse(log.getRawResponse());
        grievance.setAiAnalyzedAt(Instant.now());
    }

    private void attachLogToGrievance(String grievanceId, StoredImage storedImage, AiAnalysisLog log) {
        Grievance grievance = grievanceRepository.findById(grievanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance not found: " + grievanceId));
        if (grievance.getBeforeImageId() == null) {
            grievance.setBeforeImageId(storedImage.getId());
            grievance.setBeforePhoto("/api/images/" + storedImage.getId());
        }
        applyAiLogToGrievance(grievance, log);
        grievanceRepository.save(grievance);
    }

    private Department resolveDepartment(String departmentId, String departmentName) {
        if (departmentId != null && !departmentId.isBlank()) {
            return departmentRepository.findById(departmentId.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentId));
        }
        if (departmentName != null && !departmentName.isBlank()) {
            return departmentRepository.findByNameIgnoreCase(departmentName.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentName));
        }
        throw new BadRequestException("Either departmentId or departmentName is required.");
    }

    private String serializeResult(AiPredictionResult result) {
        try {
            return objectMapper.writeValueAsString(result);
        } catch (JsonProcessingException ex) {
            return "{\"score\":" + result.score() + ",\"level\":\"" + result.level() + "\",\"count\":" + result.count() + "}";
        }
    }
}
