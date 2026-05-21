package com.atelie.ecommerce.infrastructure.service.media;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = false)
public class LocalStorageService implements MediaGateway, MediaStorageProvider {

	private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);

    private final JpaMediaAssetRepository repo;
    private final MediaPersistenceMapper mapper;
    private final Path uploadDir;
    private final String baseUrl;
    private final long maxUploadBytes;
    private final List<String> allowedMimeTypes;
    private final EntityManager entityManager;

    public LocalStorageService(JpaMediaAssetRepository repo, MediaPersistenceMapper mapper,
            @Value("${app.storage.local.path:./uploads}") String uploadPath,
            @Value("${app.storage.local.base-url:http://localhost:8000/api/local-media}") String baseUrl,
            @Value("${app.max-upload-mb:50}") long maxUploadMb,
            @Value("${app.allowed-mime-types:image/png,image/jpeg,image/webp,video/mp4,video/webm,video/quicktime}") String allowedMime,
            EntityManager entityManager) {
        this.repo = repo;
        this.mapper = mapper;
        this.uploadDir = Paths.get(uploadPath);
        this.baseUrl = baseUrl;
        this.maxUploadBytes = maxUploadMb * 1024L * 1024L;
        this.allowedMimeTypes = Arrays.asList(allowedMime.split(","));
        this.entityManager = entityManager;
    }

	@PostConstruct
	public void initializeStorageService() {
		try {
			Files.createDirectories(uploadDir);
			log.info("LocalStorageService initialized - uploadDir: {}, baseUrl: {}", uploadDir, baseUrl);
		} catch (IOException exception) {
			throw new MediaStorageException("Failed to create upload directory: " + uploadDir, exception);
		}
	}

	@Override
	public MediaAsset upload(byte[] content, String originalFilename, String contentType, boolean isPublic) {
		validateContent(content);
		String filename = generateFilename(originalFilename, contentType);
		Path targetPath = uploadDir.resolve(filename);
		try {
			Files.write(targetPath, content);
		} catch (IOException exception) {
			throw new MediaStorageException("Failed to write file: " + filename, exception);
		}
		return saveAsset(filename, originalFilename, contentType, (long) content.length, isPublic);
	}

	private MediaAsset saveAsset(String filename, String originalFilename, String contentType, Long size,
			boolean isPublic) {
		String assetUrl = baseUrl + "/" + filename;
		MediaAssetEntity saved = repo.findByStorageKey(assetUrl).orElseGet(() -> {
			MediaAssetEntity asset = new MediaAssetEntity();
			asset.setStorageKey(assetUrl);
			asset.setOriginalFilename(originalFilename);
			asset.setMimeType(contentType != null ? contentType : "application/octet-stream");
			asset.setSizeBytes(size);
			asset.setPublic(isPublic);
			asset.setCreatedAt(Instant.now());
			asset.setChecksumSha256(calculateChecksum(assetUrl));
			MediaAssetType type = determineType(contentType);
			asset.setType(type);
			return repo.save(asset);
		});
		return mapper.toDomain(saved);
	}

	@Override
	public Optional<MediaAsset> findById(Long assetId) {
		return repo.findById(assetId).map(mapper::toDomain);
	}

	public Optional<Resource> loadPublic(Long assetId) {
		return repo.findById(assetId).map(asset -> {
			String filename = extractFilename(asset.getStorageKey());
			Path path = uploadDir.resolve(filename);
			try {
				Resource resource = new UrlResource(path.toUri());
				if (resource.exists() && resource.isReadable()) {
					return resource;
				}
			} catch (Exception exception) {
				log.warn("Failed to load media file: {}", filename);
			}
			return null;
		});
	}

	@Override
	public Optional<String> getUrl(long assetId) {
		return repo.findById(assetId).map(MediaAssetEntity::getStorageKey);
	}

	@Override
	public byte[] getContent(long assetId) {
		return getUrl(assetId).map(assetUrl -> {
			String filename = extractFilename(assetUrl);
			Path path = uploadDir.resolve(filename);
			try {
				return Files.readAllBytes(path);
			} catch (IOException exception) {
				throw new MediaStorageException("Failed to read content from: " + filename, exception);
			}
		}).orElseThrow(() -> new IllegalArgumentException("Media not found for ID: " + assetId));
	}

	@Override
	public void delete(long assetId) {
		repo.findById(assetId).ifPresent(asset -> {
			deleteFromDisk(asset.getStorageKey());
			repo.delete(asset);
		});
	}

    @Override
    public void delete(String assetUrl) {
        if (assetUrl == null)
            return;
        Optional<MediaAssetEntity> asset = repo.findByStorageKey(assetUrl);
        deleteFromDisk(assetUrl);
        asset.ifPresent(repo::delete);
    }

	private void deleteFromDisk(String assetUrl) {
		try {
			String filename = extractFilename(assetUrl);
			Path path = uploadDir.resolve(filename);
			Files.deleteIfExists(path);
		} catch (Exception exception) {
			log.warn("Failed to delete file from disk: {}", assetUrl);
		}
	}

	private String extractFilename(String assetUrl) {
		if (assetUrl == null)
			return null;
		int lastSlash = assetUrl.lastIndexOf('/');
		return lastSlash >= 0 ? assetUrl.substring(lastSlash + 1) : assetUrl;
	}

	@Override
	public String upload(MultipartFile file) {
		try {
			MediaAsset asset = upload(file.getBytes(), file.getOriginalFilename(), file.getContentType(), true);
			return asset.getStorageKey();
		} catch (IOException exception) {
			throw new MediaStorageException("Failed to read multipart file", exception);
		}
	}

	@Override
	public String upload(byte[] bytes) {
		MediaAsset asset = upload(bytes, "upload.bin", "application/octet-stream", true);
		return asset.getStorageKey();
	}

	@Override
	public String deleteByPublicId(String publicId, String resourceType) {
		if (publicId == null || publicId.isBlank()) {
			return "ok";
		}
		// `extractPublicId` retorna apenas o filename, mas o `media_assets.storage_key`
		// guarda a URL completa (baseUrl + "/" + filename). Reconstruímos a URL antes
		// de delegar para `delete(String)`, que apaga o arquivo do disco e a linha
		// no DB. Caso o publicId já seja uma URL completa, `delete(String)` lida bem.
		String assetUrl = publicId.startsWith("http") ? publicId : baseUrl + "/" + publicId;
		delete(assetUrl);
		return "ok";
	}

	@Override
	public String deleteByPublicId(String publicId) {
		return deleteByPublicId(publicId, "image");
	}

	@Override
	public String transformToWebP(String assetUrl) {
		return assetUrl;
	}

    @Override
    public String extractPublicId(String assetUrl) {
        return extractFilename(assetUrl);
    }

    @Override
    public int cleanupOrphans() {
        List<String> orphanKeys = entityManager.createQuery(
                "SELECT entity.storageKey FROM MediaAssetEntity entity "
                        + "WHERE entity.storageKey NOT IN (SELECT media.url FROM ProductMediaEntity media) "
                        + "AND entity.storageKey NOT IN (SELECT media.mediaUrl FROM ReviewMediaEntity media)",
                String.class).getResultList();
        int removed = 0;
        List<MediaAssetEntity> toRemove = new ArrayList<>();
        for (String storageKey : orphanKeys) {
            repo.findByStorageKey(storageKey).ifPresent(toRemove::add);
            deleteFromDisk(storageKey);
        }
        if (!toRemove.isEmpty()) {
            repo.deleteAll(toRemove);
            removed = toRemove.size();
        }
        if (removed > 0) {
            log.info("cleanupOrphans removed {} orphan media assets", removed);
        }
        return removed;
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
		String fileExtension = getExtension(originalFilename, contentType);
		return uuid + fileExtension;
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
		if (contentType == null)
			return MediaAssetType.IMAGE;
		if (contentType.startsWith("video/"))
			return MediaAssetType.VIDEO;
		return MediaAssetType.IMAGE;
	}

    private String calculateChecksum(String data) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] digest = messageDigest.digest(data.getBytes());
            return String.format("%032x", new BigInteger(1, digest));
        } catch (NoSuchAlgorithmException exception) {
            return null;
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
        java.util.Set<String> referencedUrls = new java.util.HashSet<>(productMediaUrls);
        referencedUrls.addAll(reviewMediaUrls);

        List<MediaAssetEntity> allAssets = repo.findAll();
        List<MediaAssetEntity> orphans = allAssets.stream()
                .filter(asset -> !referencedUrls.contains(asset.getStorageKey()))
                .collect(Collectors.toList());
        if (orphans.isEmpty()) {
            return 0;
        }
        for (MediaAssetEntity orphan : orphans) {
            deleteFromDisk(orphan.getStorageKey());
            repo.delete(orphan);
        }
        log.info("cleanupOrphans: removed {} orphan media assets from disk and DB", orphans.size());
        return orphans.size();
    }
}
