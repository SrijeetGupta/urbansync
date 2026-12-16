package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grievances", indexes = {
        @Index(name = "idx_grievances_citizen", columnList = "citizen_id"),
        @Index(name = "idx_grievances_department", columnList = "department_id"),
        @Index(name = "idx_grievances_contractor", columnList = "contractor_id"),
        @Index(name = "idx_grievances_status", columnList = "status")
})
public class Grievance {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "citizen_id", nullable = false)
    private User citizen;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "contractor_id")
    private Contractor contractor;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "before_image_id")
    private StoredImage beforeImage;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "resolution_image_id")
    private StoredImage resolutionImage;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "ai_log_id")
    private AiAnalysisLog aiLog;

    @Column(length = 120, nullable = false)
    private String category;

    @Column(length = 300, nullable = false)
    private String location;

    @Column(length = 80)
    private String coordinates;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    private GrievanceStatus status;

    @Column(name = "dept_remarks", columnDefinition = "TEXT")
    private String deptRemarks;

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
        if (updatedAt == null) {
            updatedAt = now;
        }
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

    public User getCitizen() {
        return citizen;
    }

    public void setCitizen(User citizen) {
        this.citizen = citizen;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public Contractor getContractor() {
        return contractor;
    }

    public void setContractor(Contractor contractor) {
        this.contractor = contractor;
    }

    public StoredImage getBeforeImage() {
        return beforeImage;
    }

    public void setBeforeImage(StoredImage beforeImage) {
        this.beforeImage = beforeImage;
    }

    public StoredImage getResolutionImage() {
        return resolutionImage;
    }

    public void setResolutionImage(StoredImage resolutionImage) {
        this.resolutionImage = resolutionImage;
    }

    public AiAnalysisLog getAiLog() {
        return aiLog;
    }

    public void setAiLog(AiAnalysisLog aiLog) {
        this.aiLog = aiLog;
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

    public GrievanceStatus getStatus() {
        return status;
    }

    public void setStatus(GrievanceStatus status) {
        this.status = status;
    }

    public String getDeptRemarks() {
        return deptRemarks;
    }

    public void setDeptRemarks(String deptRemarks) {
        this.deptRemarks = deptRemarks;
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
