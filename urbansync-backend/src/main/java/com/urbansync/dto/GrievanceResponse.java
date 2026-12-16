package com.urbansync.dto;

import com.urbansync.entity.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record GrievanceResponse(
        String id,
        String message,
        String citizenId,
        String citizenName,
        String citizenContact,
        String departmentId,
        String departmentName,
        String category,
        String location,
        String coordinates,
        String description,
        String beforeImageId,
        String beforePhoto,
        GrievanceStatus status,
        String contractorId,
        String contractorName,
        String contractorEmail,
        String deptRemarks,
        String resolutionImageId,
        String resolutionPhoto,
        String submittedDate,
        String updatedDate,
        boolean aiEvaluated,
        AiStatus aiStatus,
        Integer aiScore,
        String aiSeverityLevel,
        Integer aiPotholeCount,
        String aiMessage,
        Instant aiAnalyzedAt,
        List<GrievanceTimelineDto> timeline
) {
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DISPLAY_STAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

    public static GrievanceResponse from(Grievance g) {
        return from(g, true, defaultStatusMessage(g));
    }

    public static GrievanceResponse registered(Grievance g) {
        return from(g, true, "Complaint registered successfully. Your tracking ID is " + g.getId() + ".");
    }

    public static GrievanceResponse publicView(Grievance g) {
        return from(g, false, defaultStatusMessage(g));
    }

    private static String defaultStatusMessage(Grievance g) {
        return "Grievance " + g.getId() + " (" + g.getStatus().getLabel() + ").";
    }

    private static GrievanceResponse from(Grievance g, boolean includeCitizenContact, String message) {
        List<GrievanceTimelineDto> timelineDtos = g.getTimeline().stream()
                .map(GrievanceTimelineDto::from)
                .toList();

        User citizen = g.getCitizen();
        Department dept = g.getDepartment();
        Contractor contractor = g.getContractor();
        StoredImage beforeImg = g.getBeforeImage();
        StoredImage resolutionImg = g.getResolutionImage();
        AiAnalysisLog aiLog = g.getAiLog();

        String beforeImgId = beforeImg != null ? beforeImg.getId() : null;
        String resolutionImgId = resolutionImg != null ? resolutionImg.getId() : null;

        boolean aiEvaluated = aiLog != null && aiLog.getStatus() == AiStatus.COMPLETED;
        AiStatus aiStatus = aiLog != null
                ? aiLog.getStatus()
                : (dept.isPrimaryRoads() ? AiStatus.NO_IMAGE : AiStatus.SKIPPED_NON_POTHOLE_DEPARTMENT);
        String aiMessage = aiLog != null
                ? aiLog.getMessage()
                : (dept.isPrimaryRoads()
                    ? "No site image uploaded; AI pothole detection was not run."
                    : "AI pothole detection is only enabled for the Pothole department (Roads & Pothole Maintenance Division). "
                        + "For department '" + dept.getName() + "', your submission was handled directly without sending the image to the AI module.");

        String submittedDate = g.getCreatedAt() != null
                ? g.getCreatedAt().atZone(IST).toLocalDate().format(DATE_FORMAT)
                : null;
        String updatedDate = g.getUpdatedAt() != null
                ? g.getUpdatedAt().atZone(IST).toLocalDateTime().format(DISPLAY_STAMP_FORMAT)
                : null;

        return new GrievanceResponse(
                g.getId(),
                message,
                citizen.getId(),
                citizen.getName(),
                includeCitizenContact ? citizen.getContact() : null,
                dept.getId(),
                dept.getName(),
                g.getCategory(),
                g.getLocation(),
                g.getCoordinates(),
                g.getDescription(),
                beforeImgId,
                beforeImgId != null ? "/api/images/" + beforeImgId : null,
                g.getStatus(),
                contractor != null ? contractor.getId() : null,
                contractor != null ? contractor.getName() : null,
                contractor != null ? contractor.getEmail() : null,
                g.getDeptRemarks(),
                resolutionImgId,
                resolutionImgId != null ? "/api/images/" + resolutionImgId : null,
                submittedDate,
                updatedDate,
                aiEvaluated,
                aiStatus,
                aiLog != null ? aiLog.getScore() : null,
                aiLog != null ? aiLog.getSeverityLevel() : null,
                aiLog != null ? aiLog.getPotholeCount() : null,
                aiMessage,
                aiLog != null ? aiLog.getCreatedAt() : null,
                timelineDtos
        );
    }
}
