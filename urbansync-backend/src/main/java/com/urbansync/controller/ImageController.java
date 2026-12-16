package com.urbansync.controller;

import com.urbansync.dto.ImageUploadResponse;
import com.urbansync.entity.ImagePurpose;
import com.urbansync.entity.StoredImage;
import com.urbansync.security.CustomUserDetails;
import com.urbansync.service.LocalImageStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final LocalImageStorageService imageStorageService;

    public ImageController(LocalImageStorageService imageStorageService) {
        this.imageStorageService = imageStorageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImageUploadResponse> uploadImage(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "purpose", defaultValue = "GRIEVANCE_BEFORE") ImagePurpose purpose,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        MultipartFile target = (file != null && !file.isEmpty()) ? file : image;
        String uploaderId = principal != null ? principal.getId() : null;
        StoredImage saved = imageStorageService.store(target, purpose, uploaderId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ImageUploadResponse.from(saved));
    }

    @GetMapping("/{imageId}")
    public ResponseEntity<Resource> getImage(@PathVariable String imageId) {
        StoredImage metadata = imageStorageService.getMetadata(imageId);
        Resource resource = imageStorageService.loadAsResource(metadata);
        String filename = imageStorageService.getFilenameForAi(metadata);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(metadata.getContentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(resource);
    }

    @GetMapping("/{imageId}/metadata")
    public ResponseEntity<ImageUploadResponse> getImageMetadata(@PathVariable String imageId) {
        StoredImage metadata = imageStorageService.getMetadata(imageId);
        return ResponseEntity.ok(ImageUploadResponse.from(metadata));
    }
}
