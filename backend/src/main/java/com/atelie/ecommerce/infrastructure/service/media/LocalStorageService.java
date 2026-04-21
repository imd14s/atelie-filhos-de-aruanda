package com.atelie.ecommerce.infrastructure.service.media;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
            @Value("${app.storage.local.path:./uploads}") String uploadPath,
            @Value("${app.storage.local.base-url:http://localhost:8000/local-media}") String baseUrl,
            @Value("${app.max-upload-mb:50}") long maxUploadMb,
            @Value("${app.allowed-mime-types:image/png,image/jpeg,image/webp,video/mp4,video/webm,video/quicktime}") String allowedMime) {
        this.repo = repo;
        this.mapper = mapper;
        this.uploadDir = Paths.get(uploadPath);
        this.baseUrl = baseUrl;
        this.maxUploadBytes = maxUploadMb * 1024L * 1024L;
        this.allowedMimeTypes = Arrays.asList(allowedMime.split(","));
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(uploadDir);
            log.info("LocalStorageService initialized - uploadDir: {}, baseUrl: {}", uploadDir, baseUrl);
        } catch (IOException e) {
            throw new MediaStorageException("Failed to create upload directory: " + uploadDir, e);
        }
    }

    @Override
    public MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic) {
        validateContent(content);
        String filename = generateFilename(originalFilename, contentType);
        Path targetPath = uploadDir.resolve(filename);
        try {
            Files.write(targetPath, content);
        } catch (IOException e) {
            throw new MediaStorageException("Failed to write file: " + filename, e);
        }
        return saveAsset(filename, originalFilename, contentType, (long) content.length, isPublic);
    }

    private MediaAsset saveAsset(String filename, String originalFilename, String contentType, Long size, boolean isPublic) {
        String url = baseUrl + "/" + filename;
        MediaAssetEntity saved = repo.findByStorageKey(url).orElseGet(() -> {
            MediaAssetEntity asset = new MediaAssetEntity();
            asset.setStorageKey(url);
            asset.setOriginalFilename(originalFilename);
            asset.setMimeType(contentType != null ? contentType : "application/octet-stream");
            asset.setSizeBytes(size);
            asset.setPublic(isPublic);
            asset.setCreatedAt(Instant.now());
            asset.setChecksumSha256(calculateChecksum(url));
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

    public Optional<Resource> loadPublic(Long id) {
        return repo.findById(id).map(asset -> {
            String filename = extractFilename(asset.getStorageKey());
            Path path = uploadDir.resolve(filename);
            try {
                Resource resource = new UrlResource(path.toUri());
                if (resource.exists() && resource.isReadable()) {
                    return resource;
                }
            } catch (Exception e) {
                log.warn("Failed to load media file: {}", filename);
            }
            return null;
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
            Path path = uploadDir.resolve(filename);
            try {
                return Files.readAllBytes(path);
            } catch (IOException e) {
                throw new MediaStorageException("Failed to read content from: " + filename, e);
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
        if (url == null) return;
        Optional<MediaAssetEntity> asset = repo.findByStorageKey(url);
        deleteFromDisk(url);
        asset.ifPresent(repo::delete);
    }

    private void deleteFromDisk(String url) {
        try {
            String filename = extractFilename(url);
            Path path = uploadDir.resolve(filename);
            Files.deleteIfExists(path);
        } catch (Exception e) {
            log.warn("Failed to delete file from disk: {}", url);
        }
    }

    private String extractFilename(String url) {
        if (url == null) return null;
        int lastSlash = url.lastIndexOf('/');
        return lastSlash >= 0 ? url.substring(lastSlash + 1) : url;
    }

    @Override
    public String upload(MultipartFile file) {
        try {
            MediaAsset asset = upload(file.getBytes(), file.getOriginalFilename(), file.getContentType(), true);
            return asset.getStorageKey();
        } catch (IOException e) {
            throw new MediaStorageException("Failed to read multipart file", e);
        }
    }

    @Override
    public String upload(byte[] bytes) {
        MediaAsset asset = upload(bytes, "upload.bin", "application/octet-stream", true);
        return asset.getStorageKey();
    }

    @Override
    public String deleteByPublicId(String publicId, String resourceType) {
        delete(publicId);
        return "ok";
    }

    @Override
    public String deleteByPublicId(String publicId) {
        return deleteByPublicId(publicId, "image");
    }

    @Override
    public String transformToWebP(String url) {
        return url;
    }

    @Override
    public String extractPublicId(String url) {
        return extractFilename(url);
    }

    private void validateContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Content is empty");
        }
        if (content.length > maxUploadBytes) {
            throw new IllegalArgumentException("Content exceeds MAX_UPLOAD_MB");
        }
    }

    private String generateFilename(String originalFilename, String contentType) {
        String uuid = UUID.randomUUID().toString();
        String ext = getExtension(originalFilename, contentType);
        return uuid + ext;
    }

    private String getExtension(String originalFilename, String contentType) {
        if (originalFilename != null && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        if (contentType != null) {
            return switch (contentType) {
                case "image/jpeg" -> ".jpg";
                case "image/png" -> ".png";
                case "image/webp" -> ".webp";
                case "video/mp4" -> ".mp4";
                case "video/webm" -> ".webm";
                case "video/quicktime" -> ".mov";
                default -> "";
            };
        }
        return "";
    }

    private MediaAssetType determineType(String contentType) {
        if (contentType == null) return MediaAssetType.IMAGE;
        if (contentType.startsWith("video/")) return MediaAssetType.VIDEO;
        return MediaAssetType.IMAGE;
    }

    private String calculateChecksum(String data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data.getBytes());
            return String.format("%032x", new BigInteger(1, digest));
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }
}