package com.urbansync.dto;

import com.urbansync.entity.AiStatus;
import com.urbansync.entity.Grievance;
import com.urbansync.entity.GrievanceStatus;

import java.time.Instant;
import java.util.List;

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
        String landmark,
        String coordinates,
        String description,
        String beforeImageId,
        String beforePhoto,
        GrievanceStatus status,
        String contractorId,
        String contractorName,
        String contractorEmail,
        String contractorContact,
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

        return new GrievanceResponse(
                g.getId(),
                message,
                g.getCitizenId(),
                g.getCitizenName(),
                includeCitizenContact ? g.getCitizenContact() : null,
                g.getDepartmentId(),
                g.getDepartmentName(),
                g.getCategory(),
                g.getLocation(),
                g.getLandmark(),
                g.getCoordinates(),
                g.getDescription(),
                g.getBeforeImageId(),
                g.getBeforePhoto(),
                g.getStatus(),
                g.getContractorId(),
                g.getContractorName(),
                g.getContractorEmail(),
                g.getContractorContact(),
                g.getDeptRemarks(),
                g.getResolutionImageId(),
                g.getResolutionPhoto(),
                g.getSubmittedDate(),
                g.getUpdatedDate(),
                g.isAiEvaluated(),
                g.getAiStatus(),
                g.getAiScore(),
                g.getAiSeverityLevel(),
                g.getAiPotholeCount(),
                g.getAiMessage(),
                g.getAiAnalyzedAt(),
                timelineDtos
        );
    }
}
