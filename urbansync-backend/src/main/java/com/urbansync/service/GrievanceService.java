package com.urbansync.service;

import com.urbansync.dto.CreateGrievanceRequest;
import com.urbansync.dto.GrievanceResponse;
import com.urbansync.entity.*;
import com.urbansync.exception.BadRequestException;
import com.urbansync.exception.ConflictException;
import com.urbansync.exception.ForbiddenException;
import com.urbansync.exception.ResourceNotFoundException;
import com.urbansync.repository.ContractorRepository;
import com.urbansync.repository.DepartmentRepository;
import com.urbansync.repository.GrievanceRepository;
import com.urbansync.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class GrievanceService {

    private static final DateTimeFormatter DISPLAY_STAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
    private static final double DUPLICATE_RADIUS_METERS = 200.0;
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    private final GrievanceRepository grievanceRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final ContractorRepository contractorRepository;
    private final LocalImageStorageService imageStorageService;
    private final AiRoutingService aiRoutingService;

    public GrievanceService(
            GrievanceRepository grievanceRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            ContractorRepository contractorRepository,
            LocalImageStorageService imageStorageService,
            AiRoutingService aiRoutingService
    ) {
        this.grievanceRepository = grievanceRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.contractorRepository = contractorRepository;
        this.imageStorageService = imageStorageService;
        this.aiRoutingService = aiRoutingService;
    }

    @Transactional
    public GrievanceResponse createGrievance(
            String citizenId,
            CreateGrievanceRequest request,
            MultipartFile imageFile
    ) {
        User citizen = userRepository.findById(citizenId)
                .orElseThrow(() -> new ResourceNotFoundException("Citizen account not found."));

        Department department = resolveDepartmentForGrievance(
                request.departmentId(),
                request.departmentName(),
                request.category()
        );

        String normalizedCoordinates = normalizeAndValidateCoordinates(request.coordinates());
        if (normalizedCoordinates != null) {
            rejectIfActiveDuplicateNearby(department.getId(), normalizedCoordinates);
        }

        String category = (request.category() == null || request.category().isBlank())
                ? (department.isPrimaryRoads() ? "Road Pothole" : department.getCategory())
                : request.category().trim();

        String grievanceId = generateNextGrievanceId();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        String todayIso = today.toString();
        String nowStamp = LocalDateTime.now(ZoneId.of("Asia/Kolkata")).format(DISPLAY_STAMP_FORMAT);

        Grievance grievance = new Grievance();
        grievance.setId(grievanceId);
        grievance.setCitizenId(citizen.getId());
        grievance.setCitizenName(citizen.getName());
        grievance.setCitizenContact(citizen.getContact());
        grievance.setDepartmentId(department.getId());
        grievance.setDepartmentName(department.getName());
        grievance.setCategory(category);
        grievance.setLocation(request.location().trim());
        grievance.setLandmark(request.landmark() != null ? request.landmark().trim() : null);
        grievance.setCoordinates(normalizedCoordinates);
        grievance.setDescription(request.description().trim());
        grievance.setStatus(GrievanceStatus.SUBMITTED);
        grievance.setDeptRemarks("Awaiting review by " + department.getName() + ".");
        grievance.setSubmittedDate(todayIso);
        grievance.setUpdatedDate(nowStamp);
        grievance.addTimelineEntry(
                "Complaint Lodged",
                "Grievance registered by citizen for " + department.getName() + ".",
                nowStamp
        );

        StoredImage storedImage = resolveBeforeImage(imageFile, request.beforeImageId(), citizen.getId());
        if (storedImage != null) {
            grievance.setBeforeImageId(storedImage.getId());
            grievance.setBeforePhoto("/api/images/" + storedImage.getId());
        }

        // Persist grievance first so foreign/log references exist, then evaluate image via AI router
        grievance = grievanceRepository.save(grievance);

        if (storedImage != null) {
            AiAnalysisLog aiLog = aiRoutingService.evaluateStoredImage(
                    storedImage,
                    department,
                    grievance.getId(),
                    citizen.getId()
            );
            aiRoutingService.applyAiLogToGrievance(grievance, aiLog);
            grievance = grievanceRepository.save(grievance);
        } else if (!aiRoutingService.isPotholeDepartment(department)) {
            grievance.setAiEvaluated(false);
            grievance.setAiStatus(AiStatus.SKIPPED_NON_POTHOLE_DEPARTMENT);
            grievance.setAiMessage(aiRoutingService.buildNonPotholeDepartmentMessage(department));
            grievance = grievanceRepository.save(grievance);
        } else {
            grievance.setAiEvaluated(false);
            grievance.setAiStatus(AiStatus.NO_IMAGE);
            grievance.setAiMessage("No site image uploaded; AI pothole detection was not run.");
            grievance = grievanceRepository.save(grievance);
        }

        return GrievanceResponse.registered(grievance);
    }

    public List<GrievanceResponse> getPublicFeed() {
        return grievanceRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(GrievanceResponse::publicView)
                .toList();
    }

    public GrievanceResponse trackById(String grievanceId) {
        String cleanId = grievanceId == null ? "" : grievanceId.trim().toUpperCase(Locale.ROOT);
        Grievance grievance = grievanceRepository.findById(cleanId)
                .orElseThrow(() -> new ResourceNotFoundException("No grievance found matching ID: " + grievanceId));
        return GrievanceResponse.publicView(grievance);
    }

    public List<GrievanceResponse> getCitizenGrievances(String citizenId) {
        return grievanceRepository.findByCitizenIdOrderByCreatedAtDesc(citizenId).stream()
                .map(GrievanceResponse::from)
                .toList();
    }

    public List<GrievanceResponse> getAllGrievances(String statusFilter) {
        return getGrievancesForDepartment(null, statusFilter);
    }

    public List<GrievanceResponse> getGrievancesForDepartment(String departmentId, String statusFilter) {
        boolean hasStatus = statusFilter != null && !statusFilter.isBlank() && !"All".equalsIgnoreCase(statusFilter.trim());
        GrievanceStatus status = hasStatus ? GrievanceStatus.fromValue(statusFilter) : null;

        List<Grievance> list;
        if (departmentId != null && !departmentId.isBlank()) {
            list = hasStatus
                    ? grievanceRepository.findByDepartmentIdAndStatusOrderByCreatedAtDesc(departmentId, status)
                    : grievanceRepository.findByDepartmentIdOrderByCreatedAtDesc(departmentId);
        } else {
            list = hasStatus
                    ? grievanceRepository.findByStatusOrderByCreatedAtDesc(status)
                    : grievanceRepository.findAllByOrderByCreatedAtDesc();
        }
        return list.stream().map(GrievanceResponse::from).toList();
    }

    @Transactional
    public GrievanceResponse acceptAndAssignContractor(
            String grievanceId,
            String actorDepartmentId,
            String contractorId,
            String remark
    ) {
        Grievance grievance = findGrievance(grievanceId);
        assertDepartmentAccess(grievance, actorDepartmentId);
        if (grievance.getStatus() != GrievanceStatus.SUBMITTED) {
            throw new BadRequestException("Only Submitted grievances can be accepted and assigned a contractor.");
        }

        Contractor contractor = contractorRepository.findById(contractorId.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Contractor not found: " + contractorId));

        String nowStamp = currentDisplayTimestamp();
        grievance.setStatus(GrievanceStatus.ACCEPTED);
        grievance.setContractorId(contractor.getId());
        grievance.setContractorName(contractor.getName());
        grievance.setContractorEmail(contractor.getEmail());
        grievance.setContractorContact(contractor.getContact());
        grievance.setDeptRemarks(remark.trim());
        grievance.setUpdatedDate(nowStamp);
        grievance.addTimelineEntry(
                "Contractor Mobilized",
                remark.trim() + " (Assigned: " + contractor.getName() + ")",
                nowStamp
        );

        return GrievanceResponse.from(grievanceRepository.save(grievance));
    }

    @Transactional
    public GrievanceResponse rejectGrievance(String grievanceId, String actorDepartmentId, String remark) {
        Grievance grievance = findGrievance(grievanceId);
        assertDepartmentAccess(grievance, actorDepartmentId);
        if (grievance.getStatus() != GrievanceStatus.SUBMITTED) {
            throw new BadRequestException("Only Submitted grievances can be declined.");
        }

        String nowStamp = currentDisplayTimestamp();
        grievance.setStatus(GrievanceStatus.DECLINED);
        grievance.setDeptRemarks(remark.trim());
        grievance.setUpdatedDate(nowStamp);
        grievance.addTimelineEntry("Complaint Rejected", remark.trim(), nowStamp);

        return GrievanceResponse.from(grievanceRepository.save(grievance));
    }

    @Transactional
    public GrievanceResponse markInProgress(String grievanceId, String actorDepartmentId, String remark) {
        Grievance grievance = findGrievance(grievanceId);
        assertDepartmentAccess(grievance, actorDepartmentId);
        if (grievance.getStatus() != GrievanceStatus.ACCEPTED) {
            throw new BadRequestException("Only Accepted grievances can be moved to In Progress.");
        }

        String nowStamp = currentDisplayTimestamp();
        grievance.setStatus(GrievanceStatus.IN_PROGRESS);
        grievance.setDeptRemarks(remark.trim());
        grievance.setUpdatedDate(nowStamp);
        grievance.addTimelineEntry("Restoration Underway", remark.trim(), nowStamp);

        return GrievanceResponse.from(grievanceRepository.save(grievance));
    }

    @Transactional
    public GrievanceResponse resolveGrievance(
            String grievanceId,
            String deptUserId,
            String actorDepartmentId,
            MultipartFile resolutionPhotoFile,
            String resolutionImageId,
            String remark
    ) {
        Grievance grievance = findGrievance(grievanceId);
        assertDepartmentAccess(grievance, actorDepartmentId);
        if (grievance.getStatus() != GrievanceStatus.IN_PROGRESS) {
            throw new BadRequestException("Only In Progress grievances can be marked as Resolved.");
        }

        StoredImage resolutionImage;
        if (resolutionPhotoFile != null && !resolutionPhotoFile.isEmpty()) {
            resolutionImage = imageStorageService.store(resolutionPhotoFile, ImagePurpose.GRIEVANCE_RESOLUTION, deptUserId);
        } else if (resolutionImageId != null && !resolutionImageId.isBlank()) {
            resolutionImage = imageStorageService.getMetadata(resolutionImageId.trim());
        } else {
            throw new BadRequestException("Please upload the final resolution photograph (JPG, JPEG, or PNG) before marking as Resolved.");
        }

        String closingRemark = (remark == null || remark.isBlank())
                ? "Pothole filled, compacted, and road surface restored."
                : remark.trim();
        String nowStamp = currentDisplayTimestamp();

        grievance.setStatus(GrievanceStatus.RESOLVED);
        grievance.setResolutionImageId(resolutionImage.getId());
        grievance.setResolutionPhoto("/api/images/" + resolutionImage.getId());
        grievance.setDeptRemarks(closingRemark);
        grievance.setUpdatedDate(nowStamp);
        grievance.addTimelineEntry("Surface Restored", closingRemark, nowStamp);

        return GrievanceResponse.from(grievanceRepository.save(grievance));
    }

    private void rejectIfActiveDuplicateNearby(String departmentId, String newCoordinates) {
        double[] target = parseCoordinates(newCoordinates);
        if (target == null) {
            return;
        }

        List<Grievance> existingInDept = grievanceRepository.findByDepartmentIdOrderByCreatedAtDesc(departmentId);
        for (Grievance previous : existingInDept) {
            double[] prevCoords = parseCoordinates(previous.getCoordinates());
            if (prevCoords == null) {
                continue;
            }
            double distanceMeters = haversineDistanceMeters(target[0], target[1], prevCoords[0], prevCoords[1]);
            if (distanceMeters <= DUPLICATE_RADIUS_METERS && previous.getStatus().isActiveWorkload()) {
                throw new ConflictException(String.format(
                        "Duplicate complaint rejected: an active complaint (%s, status: %s) already exists within %dm (%.1fm) of this location.",
                        previous.getId(),
                        previous.getStatus().getLabel(),
                        (int) DUPLICATE_RADIUS_METERS,
                        distanceMeters
                ));
            }
        }
    }

    private String normalizeAndValidateCoordinates(String rawCoordinates) {
        if (rawCoordinates == null || rawCoordinates.isBlank()) {
            return null;
        }
        double[] parsed = parseCoordinates(rawCoordinates);
        if (parsed == null) {
            throw new BadRequestException("Invalid coordinates format. Expected 'latitude, longitude'.");
        }
        return rawCoordinates.trim();
    }

    private double[] parseCoordinates(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.trim().split(",");
        if (parts.length != 2) {
            return null;
        }
        try {
            double lat = Double.parseDouble(parts[0].trim());
            double lng = Double.parseDouble(parts[1].trim());
            if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
                return null;
            }
            return new double[]{lat, lng};
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private double haversineDistanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }

    private void assertDepartmentAccess(Grievance grievance, String actorDepartmentId) {
        if (actorDepartmentId != null && !actorDepartmentId.isBlank()
                && !actorDepartmentId.equals(grievance.getDepartmentId())) {
            throw new ForbiddenException("You can only manage grievances assigned to your department.");
        }
    }

    private StoredImage resolveBeforeImage(MultipartFile imageFile, String beforeImageId, String userId) {
        if (imageFile != null && !imageFile.isEmpty()) {
            return imageStorageService.store(imageFile, ImagePurpose.GRIEVANCE_BEFORE, userId);
        }
        if (beforeImageId != null && !beforeImageId.isBlank()) {
            return imageStorageService.getMetadata(beforeImageId.trim());
        }
        return null;
    }

    private Department resolveDepartmentForGrievance(String departmentId, String departmentName, String category) {
        if (departmentId != null && !departmentId.isBlank()) {
            return departmentRepository.findById(departmentId.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentId));
        }
        if (departmentName != null && !departmentName.isBlank()) {
            return departmentRepository.findByNameIgnoreCase(departmentName.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentName));
        }
        if (category != null && !category.isBlank()) {
            String lowerCat = category.toLowerCase(Locale.ROOT);
            if (!isPotholeCategory(lowerCat)) {
                return departmentRepository.findAll().stream()
                        .filter(d -> d.getName().equalsIgnoreCase(category.trim())
                                || d.getCategory().equalsIgnoreCase(category.trim())
                                || d.getName().toLowerCase(Locale.ROOT).contains(lowerCat)
                                || d.getCategory().toLowerCase(Locale.ROOT).contains(lowerCat))
                        .findFirst()
                        .orElseThrow(() -> new BadRequestException(
                                "No registered department matches category '" + category + "'. Please select a valid departmentId."));
            }
        }
        return departmentRepository.findFirstByPrimaryRoadsTrue()
                .orElseThrow(() -> new ResourceNotFoundException("Primary Pothole & Roads department is not configured."));
    }

    private boolean isPotholeCategory(String lowerCat) {
        return lowerCat.contains("pothole")
                || lowerCat.contains("road")
                || lowerCat.contains("asphalt")
                || lowerCat.contains("cave-in")
                || lowerCat.contains("waterlogged pit");
    }

    private Grievance findGrievance(String grievanceId) {
        return grievanceRepository.findById(grievanceId.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Grievance not found: " + grievanceId));
    }

    private String currentDisplayTimestamp() {
        return LocalDateTime.now(ZoneId.of("Asia/Kolkata")).format(DISPLAY_STAMP_FORMAT);
    }

    private synchronized String generateNextGrievanceId() {
        int year = LocalDate.now(ZoneId.of("Asia/Kolkata")).getYear();
        String prefix = "URB-" + year + "-";
        int maxSeq = 1000;
        for (String id : grievanceRepository.findIdsByPrefix(prefix + "%")) {
            try {
                int seq = Integer.parseInt(id.substring(prefix.length()));
                if (seq > maxSeq) {
                    maxSeq = seq;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return prefix + (maxSeq + 1);
    }
}
