package com.atelie.ecommerce.api.media;

import java.net.URI;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.dto.media.MediaResponse;
import com.atelie.ecommerce.application.service.media.MediaApplicationService;
import com.atelie.ecommerce.domain.media.model.MediaAsset;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Controller for Media Management. Follows RESTful and Clean Architecture:
 * depends on the ApplicationService layer and does not contain
 * infrastructure or persistence logic.
 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
@Tag(name = "Mídia", description = "Upload entity recuperação de arquivos de mídia")
public class MediaController {

	private final MediaApplicationService mediaService;

	/**
	 * RESTful endpoint for media upload.
	 * Changed from /upload to the resource root POST /api/media (RFC 7807).
	 *
	 * @param file     the multipart file to upload
	 * @param category optional category for organization
	 * @param isPublic whether the file should be publicly accessible
	 * @return 201 Created with the MediaResponse body
	 */
	@PostMapping
	@Operation(summary = "Realiza o upload de uma mídia")
	public ResponseEntity<MediaResponse> upload(@RequestParam("file") MultipartFile file,
			@RequestParam(value = "category", required = false) String category,
			@RequestParam(value = "public", defaultValue = "false") boolean isPublic) {

		MediaAsset saved = mediaService.upload(file, category, isPublic);

		return ResponseEntity.status(HttpStatus.CREATED).body(new MediaResponse(String.valueOf(saved.getId()),
				saved.getStorageKey(), saved.getType(), saved.getOriginalFilename()));
	}

	/**
	 * Retrieves and redirects to the public URL of a media asset.
	 *
	 * @param filename the filename (which may encode the media ID)
	 * @return 302 Found redirect to the media URL, or 404 if not found
	 */
	@GetMapping("/public/{filename:.+}")
	@Operation(summary = "Redireciona para a URL pública da mídia")
	public ResponseEntity<Void> downloadPublic(@PathVariable("filename") String filename) {
		long mediaId;
		try {
			String idStr = filename;
			if (idStr.contains(".")) {
				idStr = idStr.substring(0, idStr.lastIndexOf("."));
			}
			mediaId = Long.parseLong(idStr);
		} catch (NumberFormatException entity) {
			return ResponseEntity.notFound().build();
		}

		return mediaService.getUrl(mediaId)
				.map(mediaUrl -> ResponseEntity.status(HttpStatus.FOUND).location(URI.create(mediaUrl)).<Void>build())
				.orElse(ResponseEntity.notFound().build());
	}

	/**
	 * Sets a media asset as the cover image for its associated variant.
	 * Only accessible by ADMIN users.
	 *
	 * @param id the ID of the media asset to set as cover
	 * @return 200 OK with the MediaResponse body
	 */
	@PatchMapping("/{id}/cover")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Define uma mídia como capa da variante")
	public ResponseEntity<MediaResponse> setAsCover(@PathVariable Long id) {
		MediaResponse response = mediaService.setAsCover(id);
		return ResponseEntity.ok(response);
	}
}
