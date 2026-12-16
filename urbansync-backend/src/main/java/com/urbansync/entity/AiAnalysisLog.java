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

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "image_id")
    private StoredImage image;

    @Column(name = "grievance_id", length = 36)
    private String grievanceId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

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

    public StoredImage getImage() {
        return image;
    }

    public void setImage(StoredImage image) {
        this.image = image;
    }

    public String getGrievanceId() {
        return grievanceId;
    }

    public void setGrievanceId(String grievanceId) {
        this.grievanceId = grievanceId;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
