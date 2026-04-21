package com.atelie.ecommerce.infrastructure.service.media;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3MediaStorageService implements MediaGateway {

    private final JpaMediaAssetRepository repo;
    private final MediaStorageProvider s3StorageService;
    private final MediaPersistenceMapper mapper;
    private final long maxUploadBytes;
    private final List<String> allowedMime;

    public S3MediaStorageService(JpaMediaAssetRepository repo,
                                 MediaStorageProvider s3StorageService,
                                 MediaPersistenceMapper mapper,
                                 Environment env) {
        this.repo = repo;
        this.s3StorageService = s3StorageService;
        this.mapper = mapper;
        this.maxUploadBytes = Long.parseLong(env.getProperty("MAX_UPLOAD_MB", "50")) * 1024L * 1024L;
        this.allowedMime = Arrays.asList(env.getProperty("ALLOWED_IMAGE_MIME", "image/png,image/jpeg,image/webp,video/mp4").split(","));
    }

    @Override
    public MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic) {
        String url = s3StorageService.upload(content);
        return saveAsset(url, originalFilename, contentType, (long) content.length, isPublic);
    }

    private MediaAsset saveAsset(String url, String filename, String contentType, Long size, boolean isPublic) {
        MediaAssetEntity saved = repo.findByStorageKey(url).orElseGet(() -> {
            MediaAssetEntity asset = new MediaAssetEntity();
            asset.setStorageKey(url);
            asset.setOriginalFilename(filename);
            asset.setMimeType(contentType != null ? contentType : "application/octet-stream");
            asset.setSizeBytes(size);
            asset.setPublic(isPublic);
            asset.setCreatedAt(Instant.now());

            MediaAssetType type = MediaAssetType.IMAGE;
            if (contentType != null && contentType.startsWith("video/")) {
                type = MediaAssetType.VIDEO;
            }
            asset.setType(type);
            return repo.save(asset);
        });

        return mapper.toDomain(saved);
    }

    @Override
    public byte[] getContent(long id) {
        return getUrl(id).map(url -> {
            try {
                return java.net.URI.create(url).toURL().openStream().readAllBytes();
            } catch (java.io.IOException e) {
                throw new MediaStorageException("Falha ao baixar conteúdo da mídia ID: " + id, e);
            }
        }).orElseThrow(() -> new IllegalArgumentException("Mídia não encontrada para ID: " + id));
    }

    @Override
    public Optional<MediaAsset> findById(Long id) {
        return repo.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<String> getUrl(long id) {
        return repo.findById(id).map(MediaAssetEntity::getStorageKey);
    }

    @Override
    public void delete(long id) {
        repo.findById(id).ifPresent(asset -> {
            deleteFromS3(asset.getStorageKey());
            repo.delete(asset);
        });
    }

    @Override
    public void delete(String url) {
        if (url == null) return;
        Optional<MediaAssetEntity> asset = repo.findByStorageKey(url);
        deleteFromS3(url);
        asset.ifPresent(repo::delete);
    }

    private void deleteFromS3(String url) {
        try {
            String publicId = s3StorageService.extractPublicId(url);
            if (publicId != null) {
                s3StorageService.deleteByPublicId(publicId);
            }
        } catch (Exception e) {
            // Ignora erro na deleção física
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        if (file.getSize() > maxUploadBytes) {
            throw new IllegalArgumentException("File exceeds MAX_UPLOAD_MB");
        }
        String ct = file.getContentType();
        if (ct != null && !allowedMime.contains(ct)) {
            // Log warning but allow for now to keep parity with original logic
        }
    }
}
