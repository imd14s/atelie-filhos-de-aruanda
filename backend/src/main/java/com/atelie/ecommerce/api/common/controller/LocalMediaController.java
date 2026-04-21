package com.atelie.ecommerce.api.common.controller;

import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.service.media.LocalStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Controller to serve locally stored media files in development/test environments.
 * 
 * This controller is only activated when app.storage.provider=local.
 * It serves files from the local filesystem instead of cloud storage.
 * 
 * URL pattern: http://localhost:8000/local-media/{filename}
 */
@RestController
@RequestMapping("/local-media")
@Slf4j
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = false)
public class LocalMediaController {

    private final LocalStorageService localStorageService;
    private final JpaMediaAssetRepository mediaRepository;
    private final String baseUrl;

    public LocalMediaController(
            LocalStorageService localStorageService,
            JpaMediaAssetRepository mediaRepository,
            @Value("${app.storage.local.base-url:http://localhost:8000/local-media}") String baseUrl) {
        this.localStorageService = localStorageService;
        this.mediaRepository = mediaRepository;
        this.baseUrl = baseUrl;
    }

    /**
     * Serves a media file by its ID.
     * 
     * @param id The media asset ID
     * @return The file content with appropriate Content-Type
     */
    @GetMapping("/id/{id}")
    public ResponseEntity<Resource> getById(@PathVariable Long id) {
        Optional<Resource> resource = localStorageService.loadPublic(id);
        
        if (resource.isEmpty()) {
            log.warn("Media not found for ID: {}", id);
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(resource.get());
    }

    /**
     * Serves a media file by its filename.
     * This endpoint is used when the URL contains the filename directly.
     * 
     * @param filename The filename (e.g., "1234567890_abc12345.jpg")
     * @return The file content with appropriate Content-Type
     */
    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> getByFilename(@PathVariable String filename) {
        log.debug("Serving local media file: {}", filename);
        
        // Build the URL that would have been stored in the database
        String url = baseUrl + "/" + filename;
        
        // Find media by URL
        Optional<MediaAssetEntity> assetOpt = mediaRepository.findByStorageKey(url);
        
        if (assetOpt.isEmpty()) {
            log.warn("Media file not found in database: {}", filename);
            return ResponseEntity.notFound().build();
        }
        
        Long id = assetOpt.get().getId();
        Optional<Resource> resource = localStorageService.loadPublic(id);
        
        if (resource.isEmpty()) {
            log.warn("Media file not found on disk: {}", filename);
            return ResponseEntity.notFound().build();
        }
        
        String contentType = assetOpt.get().getMimeType();
        return ResponseEntity.ok()
            .contentType(parseContentType(contentType))
            .body(resource.get());
    }

    /**
     * Parses Content-Type string to MediaType.
     */
    private MediaType parseContentType(String contentType) {
        if (contentType == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
