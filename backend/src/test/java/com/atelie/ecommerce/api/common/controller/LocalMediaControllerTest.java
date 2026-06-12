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

	private final LocalStorageService localStorageService = mock(LocalStorageService.class);
	private final JpaMediaAssetRepository mediaRepository = mock(JpaMediaAssetRepository.class);
	private final LocalMediaController controller = new LocalMediaController(localStorageService, mediaRepository);

	/**
	 * Cria um asset com a storage_key explícita — permite simular linhas gravadas
	 * sob qualquer scheme (http/https), como o banco de produção tem após troca de
	 * STORAGE_LOCAL_BASE_URL.
	 */
	private MediaAssetEntity asset(String storageKey, String mime, String checksum) {
		MediaAssetEntity entity = new MediaAssetEntity();
		entity.setId(1L);
		entity.setStorageKey(storageKey);
		entity.setMimeType(mime);
		entity.setChecksumSha256(checksum);
		entity.setCreatedAt(Instant.parse("2026-06-10T12:00:00Z"));
		return entity;
	}

	@Test
	@DisplayName("Serve a imagem com cache imutável de 1 ano, ETag (checksum) e Content-Type correto")
	void servesImageWithImmutableCacheAndEtag() {
		String filename = "abc.webp";
		when(mediaRepository.findFirstByStorageKeyEndingWith("/" + filename)).thenReturn(
				Optional.of(asset("https://api.example.com/api/local-media/" + filename, "image/webp", "checksum123")));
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
	@DisplayName("Regressão: lookup é por filename (sufixo) — independe do scheme http/https da storage_key")
	void looksUpByFilenameSuffixRegardlessOfScheme() {
		// Cenário do bug de prod (12/06/2026): a linha foi gravada com scheme http,
		// mas o endpoint é servido via https. O controller NÃO pode reconstruir a URL
		// com o base-url atual; deve achar pelo sufixo "/<filename>".
		String filename = "70250dc3-d374-487b-8fb9-6aa32c919ad0.jpg";
		when(mediaRepository.findFirstByStorageKeyEndingWith("/" + filename)).thenReturn(
				Optional.of(asset("http://api.srv1710396.hstgr.cloud/api/local-media/" + filename, "image/jpeg", "c1")));
		when(localStorageService.loadPublic(1L)).thenReturn(Optional.of(mock(Resource.class)));

		ResponseEntity<Resource> response = controller.getByFilename(filename);

		assertEquals(HttpStatus.OK, response.getStatusCode(), "deve servir mesmo com scheme divergente na storage_key");
		assertEquals("image/jpeg", response.getHeaders().getContentType().toString());
	}

	@Test
	@DisplayName("Arquivo inexistente no banco responde 404")
	void unknownFilenameReturns404() {
		when(mediaRepository.findFirstByStorageKeyEndingWith("/missing.webp")).thenReturn(Optional.empty());

		ResponseEntity<Resource> response = controller.getByFilename("missing.webp");

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
	}

	@Test
	@DisplayName("Registro existe no banco mas arquivo sumiu do disco responde 404")
	void missingFileOnDiskReturns404() {
		String filename = "ghost.webp";
		when(mediaRepository.findFirstByStorageKeyEndingWith("/" + filename))
				.thenReturn(Optional.of(asset("https://api.example.com/api/local-media/" + filename, "image/webp", "c2")));
		when(localStorageService.loadPublic(1L)).thenReturn(Optional.empty());

		ResponseEntity<Resource> response = controller.getByFilename(filename);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
	}

	@Test
	@DisplayName("Segurança: filename com path traversal não casa nenhum asset e responde 404 (sem vazar)")
	void pathTraversalFilenameReturns404() {
		// O Spring resolve o path param; ainda que chegue algo com "..", o lookup é
		// parametrizado (sem injeção) e o disco usa a storage_key do banco, nunca o
		// input cru — então o pior caso é simplesmente não casar nada.
		String malicious = "..%2f..%2fetc%2fpasswd";
		when(mediaRepository.findFirstByStorageKeyEndingWith("/" + malicious)).thenReturn(Optional.empty());

		ResponseEntity<Resource> response = controller.getByFilename(malicious);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
	}

	@Test
	@DisplayName("Segurança: filename com wildcard LIKE (%) não vaza outros arquivos — 404")
	void wildcardFilenameDoesNotLeak() {
		// '%' é escapado pelo Spring Data em EndingWith; tratado como literal, não casa.
		String wildcard = "%.webp";
		when(mediaRepository.findFirstByStorageKeyEndingWith("/" + wildcard)).thenReturn(Optional.empty());

		ResponseEntity<Resource> response = controller.getByFilename(wildcard);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
	}
}
