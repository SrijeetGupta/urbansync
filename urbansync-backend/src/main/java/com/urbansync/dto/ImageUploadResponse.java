package com.urbansync.dto;

import com.urbansync.entity.ImagePurpose;
import com.urbansync.entity.StoredImage;

import java.time.Instant;

public record ImageUploadResponse(
        String imageId,
        String originalFilename,
        String storedFilename,
        String contentType,
        long fileSize,
        String sha256Hash,
        ImagePurpose purpose,
        String url,
        Instant uploadedAt
) {
    public static ImageUploadResponse from(StoredImage image) {
        return new ImageUploadResponse(
                image.getId(),
                image.getOriginalFilename(),
                image.getStoredFilename(),
                image.getContentType(),
                image.getFileSize(),
                image.getSha256Hash(),
                image.getPurpose(),
                "/api/images/" + image.getId(),
                image.getCreatedAt()
        );
    }
}
