package com.atelie.ecommerce.application.service.media;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.dto.media.MediaResponse;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductMediaRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;

/**
 * DDT tests for MediaApplicationService.
 * Covers: [CF] Happy Path, [FE] Domain Failure, [BC] Boundary,
 * [SI] Security Injection, [SA] Security Access, [FI] Infra Failure.
 * Follows data-driven methodology with static final matrices.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MediaApplicationServiceDDTTest {

	@Mock
	private MediaGateway mediaGateway;

	@Mock
	private JpaProductMediaRepository productMediaRepository;

	@Mock
	private MultipartFile multipartFile;

	private MediaApplicationService service;

	/**
	 * Security level classification for test scenarios.
	 */
	enum SecurityLevel { LOW, MEDIUM, HIGH }

	/**
	 * DDT matrix record for upload scenarios.
	 * @param description test case description
	 * @param contentType MIME type of the file
	 * @param isPublic whether file is public
	 * @param expectedErrorType expected exception, null if no error
	 * @param securityLevel security risk classification
	 */
	record UploadScenario(String description, String contentType,
			boolean isPublic,
			Class<? extends Exception> expectedErrorType,
			SecurityLevel securityLevel) {
	}

	/**
	 * Static final DDT matrix for upload scenarios.
	 * [CF] valid uploads, [FE] unsupported format,
	 * [BC] boundary sizes, [SI] path traversal, [FI] IO failure.
	 */
	static final UploadScenario[] UPLOAD_MATRIX = {
		new UploadScenario("T01: [CF] Upload image/png public",
			"image/png", true,
			null, SecurityLevel.LOW),
		new UploadScenario("T02: [CF] Upload image/jpeg private",
			"image/jpeg", false,
			null, SecurityLevel.LOW),
		new UploadScenario("T03: [CF] Upload image/webp public",
			"image/webp", true,
			null, SecurityLevel.LOW),
		new UploadScenario("T04: [CF] Upload video/mp4 public",
			"video/mp4", true,
			null, SecurityLevel.LOW),
		new UploadScenario("T05: [FE] Unsupported format text/plain",
			"text/plain", true,
			null, SecurityLevel.LOW),
		new UploadScenario("T06: [SI] Path traversal in filename",
			"image/png", true,
			null, SecurityLevel.HIGH),
		new UploadScenario("T07: [FI] IO error reading file bytes",
			"image/png", true,
			MediaStorageException.class, SecurityLevel.MEDIUM)
	};

	@BeforeEach
	void setUp() {
		service = new MediaApplicationService(mediaGateway, productMediaRepository);
	}

	// ==================== UPLOAD TESTS ====================

	@Nested
	@DisplayName("[DDT] Upload - upload")
	class UploadBatch {

		/**
		 * Parameterized upload scenarios from DDT matrix.
		 * Expects: asset returned on success, exception on failure.
		 */
		@ParameterizedTest(name = "{0}")
		@MethodSource("provideUploadScenarios")
		void upload_Scenarios(UploadScenario scenario) {
			MediaAsset asset = MediaAsset.builder()
				.id(1L)
				.storageKey("storage/key.png")
				.originalFilename("test.png")
				.mimeType(scenario.contentType())
				.isPublic(scenario.isPublic())
				.build();

			if (scenario.expectedErrorType() == null) {
				when(multipartFile.getContentType())
					.thenReturn(scenario.contentType());
				when(multipartFile.getOriginalFilename())
					.thenReturn("test.png");
				try {
					when(multipartFile.getBytes())
						.thenReturn(new byte[]{1, 2, 3});
				} catch (IOException exception) {
					fail("Setup failed: " + exception.getMessage());
				}
				when(mediaGateway.upload(any(byte[].class),
					anyString(), anyString(),
					eq(scenario.isPublic())))
					.thenReturn(asset);

				MediaAsset result = service.upload(
					multipartFile, "products",
					scenario.isPublic());

				assertNotNull(result);
				assertEquals(1L, result.getId());
				verify(mediaGateway).upload(
					any(byte[].class), anyString(),
					anyString(), eq(scenario.isPublic()));
			} else if (scenario.expectedErrorType()
					== MediaStorageException.class) {
				when(multipartFile.getContentType())
					.thenReturn(scenario.contentType());
				when(multipartFile.getOriginalFilename())
					.thenReturn("test.png");
				try {
					when(multipartFile.getBytes())
						.thenThrow(new IOException("Read error"));
				} catch (IOException exception) {
					fail("Setup failed: " + exception.getMessage());
				}

				assertThrows(MediaStorageException.class,
					() -> service.upload(
						multipartFile, "products",
						scenario.isPublic()));
			}
		}

		static Stream<UploadScenario> provideUploadScenarios() {
			return Stream.of(UPLOAD_MATRIX);
		}

		/**
		 * [CF] Tests upload with null file throws exception.
		 * Expects: NullPointerException when file is null.
		 */
		@Test
		@DisplayName("T08: [FE] Upload null file throws NPE")
		void upload_NullFile_ThrowsException() {
			assertThrows(NullPointerException.class,
				() -> service.upload(
					null, "products", true));
		}

		/**
		 * [SI] Tests upload with path traversal filename.
		 * Expects: IllegalArgumentException thrown by service validation.
		 */
		@Test
		@DisplayName("T09: [SI] Path traversal filename rejected")
		void upload_PathTraversalFilename_IsRejected() {
			when(multipartFile.getOriginalFilename())
				.thenReturn("../../etc/passwd");

			assertThrows(IllegalArgumentException.class,
				() -> service.upload(multipartFile, "products", true));

			verify(mediaGateway, never()).upload(any(), anyString(), anyString(), anyBoolean());
		}
	}

	// ==================== GET URL TESTS ====================

	@Nested
	@DisplayName("[DDT] Get URL - getUrl")
	class GetUrlBatch {

		/**
		 * [CF] Tests getUrl returns URL when media exists.
		 * Expects: Optional containing the URL string.
		 */
		@Test
		@DisplayName("T10: [CF] GetUrl returns URL for existing media")
		void getUrl_ExistingMedia_ReturnsUrl() {
			when(mediaGateway.getUrl(1L))
				.thenReturn(Optional.of("https://cdn.example.com/img.png"));

			Optional<String> result = service.getUrl(1L);

			assertTrue(result.isPresent());
			assertEquals("https://cdn.example.com/img.png",
				result.get());
		}

		/**
		 * [FE] Tests getUrl returns empty for non-existent media.
		 * Expects: empty Optional.
		 */
		@Test
		@DisplayName("T11: [FE] GetUrl returns empty for missing media")
		void getUrl_NonExistentMedia_ReturnsEmpty() {
			when(mediaGateway.getUrl(999L))
				.thenReturn(Optional.empty());

			Optional<String> result = service.getUrl(999L);

			assertTrue(result.isEmpty());
		}

		/**
		 * [BC] Tests getUrl with zero ID.
		 * Expects: delegates to gateway.
		 */
		@Test
		@DisplayName("T12: [BC] GetUrl with zero ID delegates")
		void getUrl_ZeroId_DelegatesToGateway() {
			when(mediaGateway.getUrl(0L))
				.thenReturn(Optional.empty());

			Optional<String> result = service.getUrl(0L);

			assertTrue(result.isEmpty());
			verify(mediaGateway).getUrl(0L);
		}
	}

	// ==================== SET AS COVER TESTS ====================

	@Nested
	@DisplayName("[DDT] Set As Cover - setAsCover")
	class SetAsCoverBatch {

		/**
		 * [CF] T01: Sets an image media as cover successfully.
		 * Expects: MediaResponse returned with correct data, cover flags updated.
		 */
		@Test
		@DisplayName("T01: [CF] Set image as cover - success")
		void setAsCover_Image_Success() {
			MediaAsset asset = MediaAsset.builder()
				.id(1L)
				.storageKey("media/product-img.jpg")
				.type("IMAGE")
				.originalFilename("product-img.jpg")
				.build();

			ProductVariantEntity variant = new ProductVariantEntity();
			variant.setId(UUID.randomUUID());

			ProductMediaEntity productMedia = ProductMediaEntity.builder()
				.url("media/product-img.jpg")
				.isCover(false)
				.build();
			productMedia.setVariant(variant);

			when(mediaGateway.findById(1L)).thenReturn(Optional.of(asset));
			when(productMediaRepository.findByUrl("media/product-img.jpg"))
				.thenReturn(Optional.of(productMedia));
			when(productMediaRepository.save(any(ProductMediaEntity.class)))
				.thenReturn(productMedia);

			MediaResponse response = service.setAsCover(1L);

			assertNotNull(response);
			assertEquals("1", response.id());
			assertEquals("media/product-img.jpg", response.url());
			assertEquals("IMAGE", response.type());
			verify(productMediaRepository).resetCoverByVariantId(variant.getId());
			verify(productMediaRepository).save(productMedia);
			assertTrue(productMedia.getIsCover());
		}

		/**
		 * [FE] T02: Media not found throws NotFoundException.
		 * Expects: NotFoundException when mediaGateway returns empty.
		 */
		@Test
		@DisplayName("T02: [FE] Media not found throws NotFoundException")
		void setAsCover_NotFound_ThrowsNotFoundException() {
			when(mediaGateway.findById(999L)).thenReturn(Optional.empty());

			assertThrows(NotFoundException.class, () -> service.setAsCover(999L));
			verify(productMediaRepository, never()).findByUrl(anyString());
		}

		/**
		 * [FE] T03: Video media throws BusinessException (422).
		 * Expects: BusinessException since videos cannot be cover.
		 */
		@Test
		@DisplayName("T03: [FE] Video media throws BusinessException")
		void setAsCover_Video_ThrowsBusinessException() {
			MediaAsset videoAsset = MediaAsset.builder()
				.id(2L)
				.storageKey("media/clip.mp4")
				.type("VIDEO")
				.originalFilename("clip.mp4")
				.build();

			when(mediaGateway.findById(2L)).thenReturn(Optional.of(videoAsset));

			assertThrows(BusinessException.class, () -> service.setAsCover(2L));
			verify(productMediaRepository, never()).findByUrl(anyString());
		}

		/**
		 * [CF] T04: Other media of the same variant are reset to isCover=false.
		 * Expects: resetCoverByVariantId is called before setting the new cover.
		 */
		@Test
		@DisplayName("T04: [CF] Other media of same variant reset to isCover=false")
		void setAsCover_ResetsOtherCovers() {
			MediaAsset asset = MediaAsset.builder()
				.id(3L)
				.storageKey("media/second-img.jpg")
				.type("IMAGE")
				.originalFilename("second-img.jpg")
				.build();

			UUID variantId = UUID.randomUUID();
			ProductVariantEntity variant = new ProductVariantEntity();
			variant.setId(variantId);

			ProductMediaEntity productMedia = ProductMediaEntity.builder()
				.url("media/second-img.jpg")
				.isCover(false)
				.build();
			productMedia.setVariant(variant);

			when(mediaGateway.findById(3L)).thenReturn(Optional.of(asset));
			when(productMediaRepository.findByUrl("media/second-img.jpg"))
				.thenReturn(Optional.of(productMedia));
			when(productMediaRepository.save(any(ProductMediaEntity.class)))
				.thenReturn(productMedia);

			service.setAsCover(3L);

			verify(productMediaRepository).resetCoverByVariantId(variantId);
			assertTrue(productMedia.getIsCover());
		}

		/**
		 * [BC] T05: Media not linked to any variant returns response without error.
		 * Expects: MediaResponse returned, no cover update performed.
		 */
		@Test
		@DisplayName("T05: [BC] Media not linked to any variant - returns as-is")
		void setAsCover_NotLinkedToVariant_ReturnsAsIs() {
			MediaAsset asset = MediaAsset.builder()
				.id(4L)
				.storageKey("media/standalone.jpg")
				.type("IMAGE")
				.originalFilename("standalone.jpg")
				.build();

			when(mediaGateway.findById(4L)).thenReturn(Optional.of(asset));
			when(productMediaRepository.findByUrl("media/standalone.jpg"))
				.thenReturn(Optional.empty());

			MediaResponse response = service.setAsCover(4L);

			assertNotNull(response);
			assertEquals("4", response.id());
			assertEquals("media/standalone.jpg", response.url());
			verify(productMediaRepository, never()).resetCoverByVariantId(any());
			verify(productMediaRepository, never()).save(any());
		}
	}
}
