package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stored_images", indexes = {
        @Index(name = "idx_stored_images_path", columnList = "file_path", unique = true),
        @Index(name = "idx_stored_images_uploader", columnList = "uploaded_by_user_id")
})
public class StoredImage {

    @Id
    @Column(length = 64, nullable = false)
    private String id;

    @Column(name = "file_path", length = 255, nullable = false, unique = true)
    private String filePath;

    @Column(name = "content_type", length = 60, nullable = false)
    private String contentType;

    @Column(name = "uploaded_by_user_id", length = 36)
    private String uploadedByUserId;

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

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getUploadedByUserId() {
        return uploadedByUserId;
    }

    public void setUploadedByUserId(String uploadedByUserId) {
        this.uploadedByUserId = uploadedByUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
