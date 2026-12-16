package com.urbansync.dto;

import com.urbansync.entity.StoredImage;

import java.time.Instant;

public record ImageUploadResponse(
        String imageId,
        String contentType,
        String url,
        Instant uploadedAt
) {
    public static ImageUploadResponse from(StoredImage image) {
        return new ImageUploadResponse(
                image.getId(),
                image.getContentType(),
                "/api/images/" + image.getId(),
                image.getCreatedAt()
        );
    }
}
