package com.atelie.ecommerce.api.common.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.service.media.LocalStorageService;

class LocalMediaControllerTest {

	private static final String BASE_URL = "http://localhost:8000/api/local-media";

	private final LocalStorageService localStorageService = mock(LocalStorageService.class);
	private final JpaMediaAssetRepository mediaRepository = mock(JpaMediaAssetRepository.class);
	private final LocalMediaController controller = new LocalMediaController(localStorageService, mediaRepository,
			BASE_URL);

	private MediaAssetEntity asset(String filename, String mime, String checksum) {
		MediaAssetEntity entity = new MediaAssetEntity();
		entity.setId(1L);
		entity.setStorageKey(BASE_URL + "/" + filename);
		entity.setMimeType(mime);
		entity.setChecksumSha256(checksum);
		entity.setCreatedAt(Instant.parse("2026-06-10T12:00:00Z"));
		return entity;
	}

	@Test
	@DisplayName("Serve a imagem com cache imutável de 1 ano, ETag (checksum) e Content-Type correto")
	void servesImageWithImmutableCacheAndEtag() {
		String filename = "abc.webp";
		when(mediaRepository.findByStorageKey(BASE_URL + "/" + filename))
				.thenReturn(Optional.of(asset(filename, "image/webp", "checksum123")));
		when(localStorageService.loadPublic(1L)).thenReturn(Optional.of(mock(Resource.class)));

		ResponseEntity<Resource> response = controller.getByFilename(filename);

		assertEquals(HttpStatus.OK, response.getStatusCode());
		String cacheControl = response.getHeaders().getCacheControl();
		assertNotNull(cacheControl, "deve ter Cache-Control");
		assertTrue(cacheControl.contains("max-age=31536000"), "deve cachear por 1 ano: " + cacheControl);
		assertTrue(cacheControl.contains("immutable"), "deve ser immutable: " + cacheControl);
		assertEquals("\"checksum123\"", response.getHeaders().getETag(), "ETag = checksum entre aspas");
		assertEquals("image/webp", response.getHeaders().getContentType().toString());
		assertTrue(response.getHeaders().getLastModified() > 0, "deve ter Last-Modified");
	}

	@Test
	@DisplayName("Arquivo inexistente no banco responde 404")
	void unknownFilenameReturns404() {
		when(mediaRepository.findByStorageKey(BASE_URL + "/missing.webp")).thenReturn(Optional.empty());

		ResponseEntity<Resource> response = controller.getByFilename("missing.webp");

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
	}
}
