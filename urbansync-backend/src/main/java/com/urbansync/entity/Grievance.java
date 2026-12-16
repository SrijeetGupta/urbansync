package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grievances", indexes = {
        @Index(name = "idx_grievances_citizen", columnList = "citizen_id"),
        @Index(name = "idx_grievances_department", columnList = "department_id"),
        @Index(name = "idx_grievances_status", columnList = "status")
})
public class Grievance {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "citizen_id", length = 36, nullable = false)
    private String citizenId;

    @Column(name = "citizen_name", length = 120, nullable = false)
    private String citizenName;

    @Column(name = "citizen_contact", length = 25, nullable = false)
    private String citizenContact;

    @Column(name = "department_id", length = 36, nullable = false)
    private String departmentId;

    @Column(name = "department_name", length = 160, nullable = false)
    private String departmentName;

    @Column(length = 120, nullable = false)
    private String category;

    @Column(length = 300, nullable = false)
    private String location;

    @Column(length = 200)
    private String landmark;

    @Column(length = 80)
    private String coordinates;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "before_image_id", length = 64)
    private String beforeImageId;

    @Column(name = "before_photo", length = 500)
    private String beforePhoto;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    private GrievanceStatus status;

    @Column(name = "contractor_id", length = 36)
    private String contractorId;

    @Column(name = "contractor_name", length = 160)
    private String contractorName;

    @Column(name = "contractor_email", length = 190)
    private String contractorEmail;

    @Column(name = "contractor_contact", length = 25)
    private String contractorContact;

    @Column(name = "dept_remarks", columnDefinition = "TEXT")
    private String deptRemarks;

    @Column(name = "resolution_image_id", length = 64)
    private String resolutionImageId;

    @Column(name = "resolution_photo", length = 500)
    private String resolutionPhoto;

    @Column(name = "submitted_date", length = 30, nullable = false)
    private String submittedDate;

    @Column(name = "updated_date", length = 50, nullable = false)
    private String updatedDate;

    @Column(name = "ai_evaluated", nullable = false)
    private boolean aiEvaluated;

    @Enumerated(EnumType.STRING)
    @Column(name = "ai_status", length = 40, nullable = false)
    private AiStatus aiStatus = AiStatus.NO_IMAGE;

    @Column(name = "ai_score")
    private Integer aiScore;

    @Column(name = "ai_severity_level", length = 30)
    private String aiSeverityLevel;

    @Column(name = "ai_pothole_count")
    private Integer aiPotholeCount;

    @Column(name = "ai_message", length = 500)
    private String aiMessage;

    @Column(name = "ai_raw_response", columnDefinition = "TEXT")
    private String aiRawResponse;

    @Column(name = "ai_analyzed_at")
    private Instant aiAnalyzedAt;

    @OneToMany(mappedBy = "grievance", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<GrievanceTimeline> timeline = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addTimelineEntry(String phase, String remark, String timestampLabel) {
        GrievanceTimeline entry = new GrievanceTimeline();
        entry.setGrievance(this);
        entry.setPhase(phase);
        entry.setRemark(remark);
        entry.setTimestampLabel(timestampLabel);
        timeline.add(entry);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCitizenId() {
        return citizenId;
    }

    public void setCitizenId(String citizenId) {
        this.citizenId = citizenId;
    }

    public String getCitizenName() {
        return citizenName;
    }

    public void setCitizenName(String citizenName) {
        this.citizenName = citizenName;
    }

    public String getCitizenContact() {
        return citizenContact;
    }

    public void setCitizenContact(String citizenContact) {
        this.citizenContact = citizenContact;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public String getCoordinates() {
        return coordinates;
    }

    public void setCoordinates(String coordinates) {
        this.coordinates = coordinates;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getBeforeImageId() {
        return beforeImageId;
    }

    public void setBeforeImageId(String beforeImageId) {
        this.beforeImageId = beforeImageId;
    }

    public String getBeforePhoto() {
        return beforePhoto;
    }

    public void setBeforePhoto(String beforePhoto) {
        this.beforePhoto = beforePhoto;
    }

    public GrievanceStatus getStatus() {
        return status;
    }

    public void setStatus(GrievanceStatus status) {
        this.status = status;
    }

    public String getContractorId() {
        return contractorId;
    }

    public void setContractorId(String contractorId) {
        this.contractorId = contractorId;
    }

    public String getContractorName() {
        return contractorName;
    }

    public void setContractorName(String contractorName) {
        this.contractorName = contractorName;
    }

    public String getContractorEmail() {
        return contractorEmail;
    }

    public void setContractorEmail(String contractorEmail) {
        this.contractorEmail = contractorEmail;
    }

    public String getContractorContact() {
        return contractorContact;
    }

    public void setContractorContact(String contractorContact) {
        this.contractorContact = contractorContact;
    }

    public String getDeptRemarks() {
        return deptRemarks;
    }

    public void setDeptRemarks(String deptRemarks) {
        this.deptRemarks = deptRemarks;
    }

    public String getResolutionImageId() {
        return resolutionImageId;
    }

    public void setResolutionImageId(String resolutionImageId) {
        this.resolutionImageId = resolutionImageId;
    }

    public String getResolutionPhoto() {
        return resolutionPhoto;
    }

    public void setResolutionPhoto(String resolutionPhoto) {
        this.resolutionPhoto = resolutionPhoto;
    }

    public String getSubmittedDate() {
        return submittedDate;
    }

    public void setSubmittedDate(String submittedDate) {
        this.submittedDate = submittedDate;
    }

    public String getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(String updatedDate) {
        this.updatedDate = updatedDate;
    }

    public boolean isAiEvaluated() {
        return aiEvaluated;
    }

    public void setAiEvaluated(boolean aiEvaluated) {
        this.aiEvaluated = aiEvaluated;
    }

    public AiStatus getAiStatus() {
        return aiStatus;
    }

    public void setAiStatus(AiStatus aiStatus) {
        this.aiStatus = aiStatus;
    }

    public Integer getAiScore() {
        return aiScore;
    }

    public void setAiScore(Integer aiScore) {
        this.aiScore = aiScore;
    }

    public String getAiSeverityLevel() {
        return aiSeverityLevel;
    }

    public void setAiSeverityLevel(String aiSeverityLevel) {
        this.aiSeverityLevel = aiSeverityLevel;
    }

    public Integer getAiPotholeCount() {
        return aiPotholeCount;
    }

    public void setAiPotholeCount(Integer aiPotholeCount) {
        this.aiPotholeCount = aiPotholeCount;
    }

    public String getAiMessage() {
        return aiMessage;
    }

    public void setAiMessage(String aiMessage) {
        this.aiMessage = aiMessage;
    }

    public String getAiRawResponse() {
        return aiRawResponse;
    }

    public void setAiRawResponse(String aiRawResponse) {
        this.aiRawResponse = aiRawResponse;
    }

    public Instant getAiAnalyzedAt() {
        return aiAnalyzedAt;
    }

    public void setAiAnalyzedAt(Instant aiAnalyzedAt) {
        this.aiAnalyzedAt = aiAnalyzedAt;
    }

    public List<GrievanceTimeline> getTimeline() {
        return timeline;
    }

    public void setTimeline(List<GrievanceTimeline> timeline) {
        this.timeline = timeline;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
