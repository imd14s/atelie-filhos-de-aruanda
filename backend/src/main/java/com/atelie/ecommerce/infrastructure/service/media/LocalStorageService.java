package com.atelie.ecommerce.infrastructure.service.media;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.*;

/**
 * Local storage service for development and testing environments.
 * Stores files on local disk instead of cloud storage (Cloudinary).
 * 
 * Activated when app.storage.provider=local in application properties.
 * 
 * Benefits:
 * - No API limits or costs during development
 * - Faster uploads (no network latency)
 * - Files can be inspected directly on disk
 */
@Service
@Slf4j
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = false)
public class LocalStorageService implements MediaGateway, MediaStorageProvider {

    private static final String UPLOAD_SUBDIR = "uploads";

    private final JpaMediaAssetRepository repo;
    private final MediaPersistenceMapper mapper;
    private final Path uploadDir;
    private final String baseUrl;
    private final long maxUploadBytes;
    private final List<String> allowedMimeTypes;

    public LocalStorageService(
            JpaMediaAssetRepository repo,
            MediaPersistenceMapper mapper,
            @Value("${app.storage.local.path:./uploads}") String storagePath,
            @Value("${app.storage.local.base-url:http://localhost:8000/local-media}") String baseUrl,
            @Value("${app.max-upload-mb:50}") long maxUploadMb,
            @Value("${app.allowed-mime-types:image/png,image/jpeg,image/webp,video/mp4,video/webm,video/quicktime}") String allowedMimeTypes) {
        
        this.repo = repo;
        this.mapper = mapper;
        this.uploadDir = Paths.get(storagePath, UPLOAD_SUBDIR).toAbsolutePath().normalize();
        this.baseUrl = baseUrl;
        this.maxUploadBytes = maxUploadMb * 1024L * 1024L;
        this.allowedMimeTypes = Arrays.asList(allowedMimeTypes.split(","));
        
        log.info("LocalStorageService initialized - uploadDir: {}, baseUrl: {}", uploadDir, baseUrl);
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(uploadDir);
            log.info("Created upload directory: {}", uploadDir);
        } catch (IOException e) {
            throw new MediaStorageException("Failed to create upload directory: " + uploadDir, e);
        }
    }

    /**
     * Stores an image file and returns the accessible URL.
     * Used by FileStorageService and ProductImageController.
     */
    public String storeImage(MultipartFile file) {
        validateFile(file);
        String filename = generateFilename(file.getOriginalFilename(), file.getContentType());
        Path targetPath = uploadDir.resolve(filename);
        
        try {
            Files.copy(file.getInputStream(), targetPath);
            log.debug("Stored file: {} -> {}", file.getOriginalFilename(), targetPath);
        } catch (IOException e) {
            throw new MediaStorageException("Failed to store file: " + file.getOriginalFilename(), e);
        }
        
        return baseUrl + "/" + filename;
    }

    @Override
    public MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic) {
        String filename = generateFilename(originalFilename, contentType);
        Path targetPath = uploadDir.resolve(filename);
        
        try {
            Files.write(targetPath, content);
            log.debug("Stored file: {} -> {}", originalFilename, targetPath);
        } catch (IOException e) {
            throw new MediaStorageException("Failed to store file: " + originalFilename, e);
        }
        
        String url = baseUrl + "/" + filename;
        
        MediaAssetEntity saved = repo.findByStorageKey(url).orElseGet(() -> {
            MediaAssetEntity asset = new MediaAssetEntity();
            asset.setStorageKey(url);
            asset.setOriginalFilename(originalFilename);
            asset.setMimeType(contentType != null ? contentType : "application/octet-stream");
            asset.setSizeBytes((long) content.length);
            asset.setPublic(isPublic);
            asset.setCreatedAt(Instant.now());
            
            MediaAssetType type = determineType(contentType);
            asset.setType(type);
            
            return repo.save(asset);
        });
        
        return mapper.toDomain(saved);
    }

    /**
     * Uploads a MultipartFile and returns the MediaAsset.
     */
    public MediaAsset upload(MultipartFile file, String category, boolean isPublic) {
        validateFile(file);
        String url = storeImage(file);
        
        MediaAssetEntity saved = repo.findByStorageKey(url).orElseGet(() -> {
            MediaAssetEntity asset = new MediaAssetEntity();
            asset.setStorageKey(url);
            asset.setOriginalFilename(file.getOriginalFilename());
            String contentType = file.getContentType();
            asset.setMimeType(contentType != null ? contentType : "application/octet-stream");
            asset.setSizeBytes(file.getSize());
            asset.setPublic(isPublic);
            asset.setCreatedAt(Instant.now());
            
            MediaAssetType type = determineType(contentType);
            asset.setType(type);
            
            return repo.save(asset);
        });
        
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<MediaAsset> findById(Long id) {
        return repo.findById(id).map(mapper::toDomain);
    }

    /**
     * Loads the resource as a Spring Resource for serving via controller.
     */
    public Optional<org.springframework.core.io.Resource> loadPublic(long id) {
        return getUrl(id).map(url -> {
            String filename = extractFilename(url);
        Path filePath = uploadDir.resolve(filename);

        if (!Files.exists(filePath)) {
            log.warn("File not found: {}", filePath);
            return null;
        }

        try {
            return new org.springframework.core.io.UrlResource(filePath.toUri());
        } catch (java.net.MalformedURLException e) {
            log.error("Invalid file path: {}", filePath, e);
            return null;
        }
    });
    }

    @Override
    public Optional<String> getUrl(long id) {
        return repo.findById(id).map(MediaAssetEntity::getStorageKey);
    }

    @Override
    public byte[] getContent(long id) {
        return getUrl(id).map(url -> {
            String filename = extractFilename(url);
            Path filePath = uploadDir.resolve(filename);
            
            try {
                return Files.readAllBytes(filePath);
            } catch (IOException e) {
                throw new MediaStorageException("Failed to read file: " + filename, e);
            }
        }).orElseThrow(() -> new IllegalArgumentException("Media not found for ID: " + id));
    }

    @Override
    public void delete(long id) {
        repo.findById(id).ifPresent(asset -> {
            deleteFromDisk(asset.getStorageKey());
            repo.delete(asset);
        });
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.startsWith(baseUrl)) return;
        
        repo.findByStorageKey(url).ifPresent(asset -> {
            deleteFromDisk(url);
            repo.delete(asset);
        });
    }
    
    // === MediaStorageProvider interface methods ===
    
    /**
     * Uploads a MultipartFile and returns the URL.
     * Implements MediaStorageProvider interface.
     */
    @Override
    public String upload(MultipartFile file) {
        return storeImage(file);
    }
    
    /**
     * Uploads raw bytes and returns the URL.
     * Implements MediaStorageProvider interface.
     */
    @Override
    public String upload(byte[] bytes) {
        String filename = generateFilename("upload.bin", "application/octet-stream");
        Path targetPath = uploadDir.resolve(filename);
        
        try {
            Files.write(targetPath, bytes);
            log.debug("Stored bytes to: {}", targetPath);
        } catch (IOException e) {
            throw new MediaStorageException("Failed to store bytes", e);
        }
        
        return baseUrl + "/" + filename;
    }
    
    /**
     * Deletes a file by public ID and resource type.
     * Implements MediaStorageProvider interface.
     */
    @Override
    public String deleteByPublicId(String publicId, String resourceType) {
        // For local storage, publicId is the filename
        Path filePath = uploadDir.resolve(publicId);
        try {
            boolean deleted = Files.deleteIfExists(filePath);
            return deleted ? "ok" : "not_found";
        } catch (IOException e) {
            log.error("Failed to delete file: {}", publicId, e);
            return "error";
        }
    }
    
    /**
     * Deletes a file by public ID (defaults to image type).
     * Implements MediaStorageProvider interface.
     */
    @Override
    public String deleteByPublicId(String publicId) {
        return deleteByPublicId(publicId, "image");
    }

    /**
     * Transforms URL to WebP format (no-op for local storage).
     * For local storage, we don't transform formats.
     */
    @Override
    public String transformToWebP(String url) {
        return url;
    }

    /**
     * Extracts public ID from URL (filename without extension).
     */
    @Override
    public String extractPublicId(String url) {
        return extractFilename(url).split("\\.")[0];
    }

    // === Private helpers ===

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        
        if (file.getSize() > maxUploadBytes) {
            throw new IllegalArgumentException("File exceeds max size of " + (maxUploadBytes / 1024 / 1024) + "MB");
        }
        
        String contentType = file.getContentType();
        if (contentType != null && !allowedMimeTypes.contains(contentType)) {
            throw new IllegalArgumentException(
                "File type not allowed: " + contentType + ". Allowed: " + allowedMimeTypes);
        }
    }

    private String generateFilename(String originalFilename, String contentType) {
        String extension = getExtension(contentType, originalFilename);
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        long timestamp = System.currentTimeMillis();
        return timestamp + "_" + uuid + extension;
    }

    private String getExtension(String contentType, String originalFilename) {
        if (originalFilename != null && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            case "video/mp4" -> ".mp4";
            case "video/webm" -> ".webm";
            case "video/quicktime" -> ".mov";
            default -> ".bin";
        };
    }

    private MediaAssetType determineType(String contentType) {
        if (contentType != null && contentType.startsWith("video/")) {
            return MediaAssetType.VIDEO;
        }
        return MediaAssetType.IMAGE;
    }

    private void deleteFromDisk(String url) {
        String filename = extractFilename(url);
        Path filePath = uploadDir.resolve(filename);
        
        try {
            Files.deleteIfExists(filePath);
            log.debug("Deleted file: {}", filePath);
        } catch (IOException e) {
            log.warn("Failed to delete file: {}", filePath, e);
        }
    }

    private String extractFilename(String url) {
        if (url == null) return "";
        int lastSlash = url.lastIndexOf("/");
        return lastSlash >= 0 ? url.substring(lastSlash + 1) : url;
    }
}
