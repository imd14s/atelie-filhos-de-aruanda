package com.atelie.ecommerce.infrastructure.service.media;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.util.*;

/**
 * Media storage service that uses Cloudinary.
 * Only activated when app.storage.provider=cloudinary.
 * 
 * @see LocalStorageService for local development storage
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "cloudinary")
public class MediaStorageService implements MediaGateway {

private final JpaMediaAssetRepository repo;
private final CloudinaryService cloudinaryService;
private final MediaPersistenceMapper mapper;
private final long maxUploadBytes;
private final List<String> allowedImageMime;

public MediaStorageService(JpaMediaAssetRepository repo,
    CloudinaryService cloudinaryService,
    MediaPersistenceMapper mapper,
                             Environment env) {
        this.repo = repo;
        this.cloudinaryService = cloudinaryService;
        this.mapper = mapper;
        this.maxUploadBytes = Long.parseLong(requireEnv(env, "MAX_UPLOAD_MB", "50")) * 1024L * 1024L;
        this.allowedImageMime = Arrays
                .asList(requireEnv(env, "ALLOWED_IMAGE_MIME", "image/png,image/jpeg,image/webp,video/mp4").split(","));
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

    /** Usado por FileStorageService e ProductImageController */
    public String storeImage(MultipartFile file) {
        validateImage(file);
        return cloudinaryService.upload(file);
    }

    /** Usado internamente e por serviços que recebem MultipartFile h(ex: ProductService) */
    public MediaAsset upload(MultipartFile file, String category, boolean isPublic) {
        String secureUrl = storeImage(file);

        MediaAssetEntity saved = repo.findByStorageKey(secureUrl).orElseGet(() -> {
            MediaAssetEntity asset = new MediaAssetEntity();
            asset.setStorageKey(secureUrl);
            asset.setOriginalFilename(file.getOriginalFilename());
            String contentType = file.getContentType();
            asset.setMimeType(contentType != null ? contentType : "application/octet-stream");
            asset.setSizeBytes(file.getSize());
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
    public MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic) {
        String secureUrl = cloudinaryService.upload(content);

        MediaAssetEntity saved = repo.findByStorageKey(secureUrl).orElseGet(() -> {
            MediaAssetEntity asset = new MediaAssetEntity();
            asset.setStorageKey(secureUrl);
            asset.setOriginalFilename(originalFilename);
            asset.setMimeType(contentType);
            asset.setSizeBytes((long) content.length);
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
    public Optional<MediaAsset> findById(Long id) {
        return repo.findById(id).map(mapper::toDomain);
    }

    /**
     * Carrega o recurso. Se for uma URL externa, faz o download do conteúdo.
     */
    public Optional<org.springframework.core.io.Resource> loadPublic(long id) {
        return getUrl(id).map(url -> {
            try {
                byte[] bytes = java.net.URI.create(url).toURL().openStream().readAllBytes();
                return new org.springframework.core.io.ByteArrayResource(bytes, "media-" + id);
            } catch (java.io.IOException e) {
                return null;
            }
        });
    }

    @Override
    public Optional<String> getUrl(long id) {
        return repo.findById(id).map(MediaAssetEntity::getStorageKey);
    }

    @Override
    public void delete(long id) {
        repo.findById(id).ifPresent(asset -> {
            deleteFromCloudinary(asset.getStorageKey(), asset.getType());
            repo.delete(asset);
        });
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.contains("cloudinary")) return;
        
        Optional<MediaAssetEntity> asset = repo.findByStorageKey(url);
        MediaAssetType type = asset.map(MediaAssetEntity::getType).orElse(MediaAssetType.IMAGE);
        
        deleteFromCloudinary(url, type);
        asset.ifPresent(repo::delete);
    }

    private void deleteFromCloudinary(String url, MediaAssetType type) {
        try {
            String publicId = cloudinaryService.extractPublicId(url);
            String resourceType = (type == MediaAssetType.VIDEO) ? "video" : "image";
            cloudinaryService.deleteByPublicId(publicId, resourceType);
        } catch (Exception e) {
            // Log e ignora erro
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        if (file.getSize() > maxUploadBytes) {
            throw new IllegalArgumentException("File exceeds MAX_UPLOAD_MB");
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return;
        }

        String ct = file.getContentType();
        if (ct == null || !allowedImageMime.contains(ct)) {
            throw new IllegalArgumentException(
                    "Tipo de arquivo não permitido: " + ct + ". Permitidos: " + allowedImageMime);
        }
    }

    private static String requireEnv(Environment env, String key, String defaultValue) {
        String value = env.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }
}
