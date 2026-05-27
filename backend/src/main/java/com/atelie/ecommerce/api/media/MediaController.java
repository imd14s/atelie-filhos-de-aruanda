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
 * Controller para Gestão de Mídia. Segue RESTful entity Clean Architecture:
 * Depende da camada ApplicationService entity não possui lógica de
 * infraestrutura ou acoplamento com persistência.
 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
@Tag(name = "Mídia", description = "Upload entity recuperação de arquivos de mídia")
public class MediaController {

	private final MediaApplicationService mediaService;

	/**
	 * Endpoint RESTful para upload de mídia. Alterado de /upload para a raiz do
	 * recurso POST /api/media (RFC 7807).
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

/** Recupera e redireciona para a URL pública da mídia. */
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
   * Deletes a media asset by its ID.
   * Expects an existing media ID as a path variable.
   * Returns 204 No Content on success, 404 if the media does not exist.
   * Requires ADMIN role.
   *
   * @param id the ID of the media asset to delete
   * @return 204 No Content on successful deletion
   */
  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Remove uma mídia pelo seu ID")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    mediaService.delete(id);
    return ResponseEntity.noContent().build();
  }

	/**
	 * Sets a media asset as the cover image for its associated variant. Only
	 * accessible by ADMIN users. Rejects video media with 422.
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
