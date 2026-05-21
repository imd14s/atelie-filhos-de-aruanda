package com.atelie.ecommerce.infrastructure.service.media;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3MediaStorageService implements MediaGateway {

    private static final Logger log = LoggerFactory.getLogger(S3MediaStorageService.class);

    private final JpaMediaAssetRepository repo;
    private final MediaStorageProvider s3StorageService;
    private final MediaPersistenceMapper mapper;
    private final long maxUploadBytes;
    private final List<String> allowedMime;
    private final EntityManager entityManager;

    public S3MediaStorageService(JpaMediaAssetRepository repo, MediaStorageProvider s3StorageService,
            MediaPersistenceMapper mapper, Environment environment, EntityManager entityManager) {
        this.repo = repo;
        this.s3StorageService = s3StorageService;
        this.mapper = mapper;
        this.maxUploadBytes = Long.parseLong(environment.getProperty("MAX_UPLOAD_MB", "50")) * 1024L * 1024L;
        this.allowedMime = Arrays.asList(
                environment.getProperty("ALLOWED_IMAGE_MIME", "image/png,image/jpeg,image/webp,video/mp4").split(","));
        this.entityManager = entityManager;
    }

	@Override
	public MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic) {
		String mediaUrl = s3StorageService.upload(content);
		return saveAsset(mediaUrl, originalFilename, contentType, (long) content.length, isPublic);
	}

	private MediaAsset saveAsset(String mediaUrl, String filename, String contentType, Long size, boolean isPublic) {
		MediaAssetEntity saved = repo.findByStorageKey(mediaUrl).orElseGet(() -> {
			MediaAssetEntity asset = new MediaAssetEntity();
			asset.setStorageKey(mediaUrl);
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
	public byte[] getContent(long mediaId) {
		return getUrl(mediaId).map(mediaUrl -> {
			try {
				return java.net.URI.create(mediaUrl).toURL().openStream().readAllBytes();
			} catch (java.io.IOException exception) {
				throw new MediaStorageException("Falha ao baixar conteúdo da mídia ID: " + mediaId, exception);
			}
		}).orElseThrow(() -> new IllegalArgumentException("Mídia não encontrada para ID: " + mediaId));
	}

	@Override
	public Optional<MediaAsset> findById(Long mediaId) {
		return repo.findById(mediaId).map(mapper::toDomain);
	}

	@Override
	public Optional<String> getUrl(long mediaId) {
		return repo.findById(mediaId).map(MediaAssetEntity::getStorageKey);
	}

	@Override
	public void delete(long mediaId) {
		repo.findById(mediaId).ifPresent(asset -> {
			deleteFromS3(asset.getStorageKey());
			repo.delete(asset);
		});
	}

	@Override
	public void delete(String mediaUrl) {
		if (mediaUrl == null)
			return;
		Optional<MediaAssetEntity> asset = repo.findByStorageKey(mediaUrl);
		deleteFromS3(mediaUrl);
		asset.ifPresent(repo::delete);
	}

    private void deleteFromS3(String mediaUrl) {
        try {
            String publicId = s3StorageService.extractPublicId(mediaUrl);
            if (publicId != null) {
                s3StorageService.deleteByPublicId(publicId);
            }
        } catch (Exception exception) {
            // Ignora erro na deleção física
        }
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public int cleanupOrphans() {
        List<String> productMediaUrls = entityManager.createQuery(
                "SELECT pm.url FROM ProductMediaEntity pm", String.class)
                .getResultList();
        List<String> reviewMediaUrls = entityManager.createQuery(
                "SELECT rm.mediaUrl FROM ReviewMediaEntity rm", String.class)
                .getResultList();
        Set<String> referencedUrls = new HashSet<>(productMediaUrls);
        referencedUrls.addAll(reviewMediaUrls);

        List<MediaAssetEntity> allAssets = repo.findAll();
        List<MediaAssetEntity> orphans = allAssets.stream()
                .filter(asset -> !referencedUrls.contains(asset.getStorageKey()))
                .collect(Collectors.toList());
        if (orphans.isEmpty()) {
            return 0;
        }
        for (MediaAssetEntity orphan : orphans) {
            deleteFromS3(orphan.getStorageKey());
            repo.delete(orphan);
        }
        log.info("cleanupOrphans: removed {} orphan media assets from S3 and DB", orphans.size());
        return orphans.size();
    }

}
