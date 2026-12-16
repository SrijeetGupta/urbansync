package com.urbansync.dto;

import com.urbansync.entity.AiAnalysisLog;
import com.urbansync.entity.AiStatus;

import java.time.Instant;

public record AiAnalysisResponse(
        String analysisId,
        String imageId,
        String imageUrl,
        String grievanceId,
        String departmentId,
        String departmentName,
        boolean aiInvoked,
        AiStatus status,
        Integer score,
        String severityLevel,
        Integer potholeCount,
        String message,
        Instant analyzedAt
) {
    public static AiAnalysisResponse from(AiAnalysisLog log) {
        String imgId = log.getImage() != null ? log.getImage().getId() : null;
        return new AiAnalysisResponse(
                log.getId(),
                imgId,
                imgId != null ? "/api/images/" + imgId : null,
                log.getGrievanceId(),
                log.getDepartment().getId(),
                log.getDepartment().getName(),
                log.isAiInvoked(),
                log.getStatus(),
                log.getScore(),
                log.getSeverityLevel(),
                log.getPotholeCount(),
                log.getMessage(),
                log.getCreatedAt()
        );
    }
}
