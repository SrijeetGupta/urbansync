package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stored_images", indexes = {
        @Index(name = "idx_stored_images_filename", columnList = "stored_filename", unique = true),
        @Index(name = "idx_stored_images_uploader", columnList = "uploaded_by_user_id")
})
public class StoredImage {

    @Id
    @Column(length = 64, nullable = false)
    private String id;

    @Column(name = "original_filename", length = 255, nullable = false)
    private String originalFilename;

    @Column(name = "stored_filename", length = 120, nullable = false, unique = true)
    private String storedFilename;

    @Column(name = "relative_path", length = 255, nullable = false)
    private String relativePath;

    @Column(name = "content_type", length = 80, nullable = false)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "sha256_hash", length = 64, nullable = false)
    private String sha256Hash;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    private ImagePurpose purpose;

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

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getStoredFilename() {
        return storedFilename;
    }

    public void setStoredFilename(String storedFilename) {
        this.storedFilename = storedFilename;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath = relativePath;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getSha256Hash() {
        return sha256Hash;
    }

    public void setSha256Hash(String sha256Hash) {
        this.sha256Hash = sha256Hash;
    }

    public ImagePurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(ImagePurpose purpose) {
        this.purpose = purpose;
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
