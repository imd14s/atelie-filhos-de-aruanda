package com.atelie.ecommerce.api.common.controller;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.service.media.LocalStorageService;

/**
 * Controller to serve locally stored media files.
 *
 * <p>
 * Serves files from the local filesystem (único storage do projeto).
 *
 * <p>
 * URL pattern: http://localhost:8000/api/local-media/{filename}
 */
@RestController
@RequestMapping("/api/local-media")
public class LocalMediaController {

	private static final Logger log = LoggerFactory.getLogger(LocalMediaController.class);

	private final LocalStorageService localStorageService;
	private final JpaMediaAssetRepository mediaRepository;
	private final String baseUrl;

	public LocalMediaController(LocalStorageService localStorageService, JpaMediaAssetRepository mediaRepository,
			// Mesma property usada pelo LocalStorageService — o controller monta a
			// storageKey igualzinho à gravação e procura no media_assets. Se as
			// duas divergirem (typo, default diferente), o lookup quebra com 404.
			@Value("${app.storage.local.base-url}") String baseUrl) {
		this.localStorageService = localStorageService;
		this.mediaRepository = mediaRepository;
		this.baseUrl = baseUrl;
	}

	/**
	 * Serves a media file by its ID.
	 *
	 * @param id
	 *            The media asset ID
	 * @return The file content with appropriate Content-Type
	 */
	@GetMapping("/id/{id}")
	public ResponseEntity<Resource> getById(@PathVariable("id") Long mediaId) {
		Optional<Resource> resource = localStorageService.loadPublic(mediaId);

		if (resource.isEmpty()) {
			log.warn("Media not found for ID: {}", mediaId);
			return ResponseEntity.notFound().build();
		}

		MediaAssetEntity asset = mediaRepository.findById(mediaId).orElse(null);
		MediaType contentType = asset != null ? parseContentType(asset.getMimeType()) : MediaType.APPLICATION_OCTET_STREAM;
		return cachedMedia(resource.get(), contentType, asset);
	}

	/**
	 * Serves a media file by its filename. This endpoint is used when the URL
	 * contains the filename directly.
	 *
	 * @param filename
	 *            The filename (e.g., "1234567890_abc12345.jpg")
	 * @return The file content with appropriate Content-Type
	 */
	@GetMapping("/{filename:.+}")
	public ResponseEntity<Resource> getByFilename(@PathVariable String filename) {
		log.debug("Serving local media file: {}", filename);

		// Build the URL that would have been stored in the database
		String mediaUrl = baseUrl + "/" + filename;

		// Find media by URL
		Optional<MediaAssetEntity> assetOpt = mediaRepository.findByStorageKey(mediaUrl);

		if (assetOpt.isEmpty()) {
			log.warn("Media file not found in database: {}", filename);
			return ResponseEntity.notFound().build();
		}

		Long mediaId = assetOpt.get().getId();
		Optional<Resource> resource = localStorageService.loadPublic(mediaId);

		if (resource.isEmpty()) {
			log.warn("Media file not found on disk: {}", filename);
			return ResponseEntity.notFound().build();
		}

		MediaType contentType = parseContentType(assetOpt.get().getMimeType());
		return cachedMedia(resource.get(), contentType, assetOpt.get());
	}

	/**
	 * Monta a resposta da mídia com cache HTTP agressivo. Os arquivos são
	 * content-addressed (nome = UUID; trocar a imagem gera um novo arquivo/URL),
	 * então o conteúdo de uma URL NUNCA muda — daí {@code immutable} + 1 ano de
	 * validade, o que faz o navegador servir do cache sem nem revalidar, aliviando
	 * o backend (1 core na VPS). ETag (checksum) e Last-Modified cobrem a rara
	 * revalidação.
	 *
	 * @param resource    o recurso (arquivo) a servir.
	 * @param contentType o Content-Type já resolvido.
	 * @param asset       o registro do asset (pode ser null) para ETag/Last-Modified.
	 * @return resposta 200 com os cabeçalhos de cache.
	 */
	private ResponseEntity<Resource> cachedMedia(Resource resource, MediaType contentType, MediaAssetEntity asset) {
		CacheControl cacheControl = CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable();
		ResponseEntity.BodyBuilder builder = ResponseEntity.ok().cacheControl(cacheControl).contentType(contentType);
		if (asset != null && asset.getChecksumSha256() != null && !asset.getChecksumSha256().isBlank()) {
			builder.eTag("\"" + asset.getChecksumSha256() + "\"");
		}
		if (asset != null && asset.getCreatedAt() != null) {
			builder.lastModified(asset.getCreatedAt());
		}
		return builder.body(resource);
	}

	/** Parses Content-Type string to MediaType. */
	private MediaType parseContentType(String contentType) {
		if (contentType == null) {
			return MediaType.APPLICATION_OCTET_STREAM;
		}
		try {
			return MediaType.parseMediaType(contentType);
		} catch (Exception exception) {
			return MediaType.APPLICATION_OCTET_STREAM;
		}
	}
}
