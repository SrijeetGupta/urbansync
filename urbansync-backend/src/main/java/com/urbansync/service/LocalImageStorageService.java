package com.urbansync.service;

import com.urbansync.config.AppProperties;
import com.urbansync.entity.ImagePurpose;
import com.urbansync.entity.StoredImage;
import com.urbansync.exception.BadRequestException;
import com.urbansync.exception.ResourceNotFoundException;
import com.urbansync.repository.StoredImageRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalImageStorageService {

    private static final Map<String, String> MIME_TO_EXT = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/gif", ".gif"
    );

    private static final Set<String> RESOLUTION_ALLOWED_MIMES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png"
    );

    private final AppProperties properties;
    private final StoredImageRepository storedImageRepository;
    private Path uploadRoot;

    public LocalImageStorageService(AppProperties properties, StoredImageRepository storedImageRepository) {
        this.properties = properties;
        this.storedImageRepository = storedImageRepository;
    }

    @PostConstruct
    public void init() {
        this.uploadRoot = Paths.get(properties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize local upload directory: " + this.uploadRoot, ex);
        }
    }

    @Transactional
    public StoredImage store(MultipartFile file, ImagePurpose purpose, String uploadedByUserId) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file is required and cannot be empty.");
        }

        if (file.getSize() > properties.getStorage().getMaxImageSizeBytes()) {
            throw new BadRequestException("Image file exceeds maximum allowed size.");
        }

        String rawContentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT).trim();
        String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename());
        String ext = extractExtension(originalFilename);

        if (!MIME_TO_EXT.containsKey(rawContentType)) {
            throw new BadRequestException("Only JPG, JPEG, PNG, and GIF image files are allowed.");
        }

        if (purpose == ImagePurpose.GRIEVANCE_RESOLUTION && !RESOLUTION_ALLOWED_MIMES.contains(rawContentType)) {
            throw new BadRequestException("Resolution proof image must be JPG, JPEG, or PNG.");
        }

        String expectedExt = MIME_TO_EXT.get(rawContentType);
        if (!ext.isEmpty() && !isExtensionCompatible(ext, rawContentType)) {
            throw new BadRequestException("Image file extension does not match its content type.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read uploaded image bytes.");
        }

        validateMagicBytes(bytes, rawContentType);

        String normalizedMime = "image/jpg".equals(rawContentType) ? "image/jpeg" : rawContentType;
        String finalExt = ext.isEmpty() ? expectedExt : ext;
        String uniqueId = "IMG-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        String storedFilename = uniqueId + finalExt;
        String folderName = purposeFolder(purpose);
        String relativePath = folderName + "/" + storedFilename;

        Path targetDir = uploadRoot.resolve(folderName).normalize();
        Path targetFile = uploadRoot.resolve(relativePath).normalize();
        if (!targetFile.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid storage path.");
        }

        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, bytes);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image on local filesystem.", ex);
        }

        StoredImage entity = new StoredImage();
        entity.setId(uniqueId);
        entity.setOriginalFilename(originalFilename);
        entity.setStoredFilename(storedFilename);
        entity.setRelativePath(relativePath);
        entity.setContentType(normalizedMime);
        entity.setFileSize(bytes.length);
        entity.setSha256Hash(sha256Hex(bytes));
        entity.setPurpose(purpose);
        entity.setUploadedByUserId(uploadedByUserId);

        return storedImageRepository.save(entity);
    }

    public StoredImage getMetadata(String imageId) {
        return storedImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found with ID: " + imageId));
    }

    public Resource loadAsResource(StoredImage image) {
        Path filePath = resolveSafePath(image.getRelativePath());
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Image file missing from local storage for ID: " + image.getId());
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid local file URI for image ID: " + image.getId());
        }
    }

    public byte[] readImageBytes(StoredImage image) {
        Path filePath = resolveSafePath(image.getRelativePath());
        try {
            if (!Files.exists(filePath)) {
                throw new ResourceNotFoundException("Image file missing from local storage for ID: " + image.getId());
            }
            return Files.readAllBytes(filePath);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read stored image from disk: " + image.getId(), ex);
        }
    }

    private Path resolveSafePath(String relativePath) {
        Path resolved = uploadRoot.resolve(relativePath).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid local storage path.");
        }
        return resolved;
    }

    private String purposeFolder(ImagePurpose purpose) {
        return switch (purpose) {
            case GRIEVANCE_BEFORE -> "grievances";
            case GRIEVANCE_RESOLUTION -> "resolutions";
            case AI_INSPECTION -> "inspections";
        };
    }

    private String sanitizeOriginalFilename(String name) {
        if (name == null || name.isBlank()) {
            return "image.jpg";
        }
        String clean = Paths.get(name).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        return clean.length() > 200 ? clean.substring(clean.length() - 200) : clean;
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    private boolean isExtensionCompatible(String ext, String mime) {
        return switch (mime) {
            case "image/jpeg", "image/jpg" -> ".jpg".equals(ext) || ".jpeg".equals(ext);
            case "image/png" -> ".png".equals(ext);
            case "image/gif" -> ".gif".equals(ext);
            default -> false;
        };
    }

    private void validateMagicBytes(byte[] bytes, String mime) {
        if (bytes.length < 4) {
            throw new BadRequestException("Uploaded file is too small to be a valid image.");
        }
        boolean valid = switch (mime) {
            case "image/jpeg", "image/jpg" ->
                    (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "image/png" ->
                    (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "image/gif" ->
                    bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
            default -> false;
        };
        if (!valid) {
            throw new BadRequestException("Uploaded file content does not match a valid JPG, PNG, or GIF image.");
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
