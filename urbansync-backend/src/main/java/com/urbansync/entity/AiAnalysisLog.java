package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_analysis_logs", indexes = {
        @Index(name = "idx_ai_logs_image", columnList = "image_id"),
        @Index(name = "idx_ai_logs_grievance", columnList = "grievance_id"),
        @Index(name = "idx_ai_logs_department", columnList = "department_id")
})
public class AiAnalysisLog {

    @Id
    @Column(length = 64, nullable = false)
    private String id;

    @Column(name = "image_id", length = 64, nullable = false)
    private String imageId;

    @Column(name = "grievance_id", length = 36)
    private String grievanceId;

    @Column(name = "department_id", length = 36, nullable = false)
    private String departmentId;

    @Column(name = "department_name", length = 160, nullable = false)
    private String departmentName;

    @Column(name = "requested_by_user_id", length = 36)
    private String requestedByUserId;

    @Column(name = "ai_invoked", nullable = false)
    private boolean aiInvoked;

    @Enumerated(EnumType.STRING)
    @Column(length = 40, nullable = false)
    private AiStatus status;

    @Column
    private Integer score;

    @Column(name = "severity_level", length = 30)
    private String severityLevel;

    @Column(name = "pothole_count")
    private Integer potholeCount;

    @Column(length = 500, nullable = false)
    private String message;

    @Column(name = "raw_response", columnDefinition = "TEXT")
    private String rawResponse;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getImageId() {
        return imageId;
    }

    public void setImageId(String imageId) {
        this.imageId = imageId;
    }

    public String getGrievanceId() {
        return grievanceId;
    }

    public void setGrievanceId(String grievanceId) {
        this.grievanceId = grievanceId;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getRequestedByUserId() {
        return requestedByUserId;
    }

    public void setRequestedByUserId(String requestedByUserId) {
        this.requestedByUserId = requestedByUserId;
    }

    public boolean isAiInvoked() {
        return aiInvoked;
    }

    public void setAiInvoked(boolean aiInvoked) {
        this.aiInvoked = aiInvoked;
    }

    public AiStatus getStatus() {
        return status;
    }

    public void setStatus(AiStatus status) {
        this.status = status;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getSeverityLevel() {
        return severityLevel;
    }

    public void setSeverityLevel(String severityLevel) {
        this.severityLevel = severityLevel;
    }

    public Integer getPotholeCount() {
        return potholeCount;
    }

    public void setPotholeCount(Integer potholeCount) {
        this.potholeCount = potholeCount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRawResponse() {
        return rawResponse;
    }

    public void setRawResponse(String rawResponse) {
        this.rawResponse = rawResponse;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
