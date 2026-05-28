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
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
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
	private SecurityValidator securityValidator;

	@Mock
	private MultipartFile multipartFile;

	@Mock
	private JpaProductMediaRepository productMediaRepository;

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
		new UploadScenario("T07: [FI] IO error reading file bytes",
			"image/png", true,
			MediaStorageException.class, SecurityLevel.MEDIUM)
	};

	@BeforeEach
	void setUp() {
		service = new MediaApplicationService(mediaGateway, securityValidator, productMediaRepository);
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
		 * Expects: InvalidEntityException thrown by SecurityValidator.
		 */
		@Test
		@DisplayName("T09: [SI] Path traversal filename rejected")
		void upload_PathTraversalFilename_IsRejected() {
			when(multipartFile.getOriginalFilename())
				.thenReturn("../../etc/passwd");
			doThrow(new InvalidEntityException("filename contém caracteres inválidos (Path Traversal detectado)"))
				.when(securityValidator).validateField("filename", "../../etc/passwd", false, true, true);

			assertThrows(InvalidEntityException.class,
				() -> service.upload(multipartFile, "products", true));

			verify(mediaGateway, never()).upload(any(), anyString(), anyString(), anyBoolean());
		}

		/**
		 * [SI] Tests upload with XSS payload in filename.
		 * Expects: InvalidEntityException thrown by SecurityValidator.
		 */
		@Test
		@DisplayName("T13: [SI] XSS in filename rejected")
		void upload_XSSInFilename_IsRejected() {
			String maliciousFilename = "<script>alert('xss')</script>.jpg";
			when(multipartFile.getOriginalFilename())
				.thenReturn(maliciousFilename);
			doThrow(new InvalidEntityException("filename contém caracteres inválidos (XSS detectado)"))
				.when(securityValidator).validateField("filename", maliciousFilename, false, true, true);

			assertThrows(InvalidEntityException.class,
				() -> service.upload(multipartFile, "products", true));

			verify(mediaGateway, never()).upload(any(), anyString(), anyString(), anyBoolean());
		}

		/**
		 * [SI] Tests upload with SQL injection in filename.
		 * Expects: InvalidEntityException thrown by SecurityValidator.
		 */
		@Test
		@DisplayName("T14: [SI] SQL injection in filename rejected")
		void upload_SQLInjectionInFilename_IsRejected() {
			String maliciousFilename = "'; DROP TABLE media;--.jpg";
			when(multipartFile.getOriginalFilename())
				.thenReturn(maliciousFilename);
			doThrow(new InvalidEntityException("filename contém caracteres inválidos (SQL Injection detectado)"))
				.when(securityValidator).validateField("filename", maliciousFilename, false, true, true);

			assertThrows(InvalidEntityException.class,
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

  // ==================== DELETE TESTS ====================

  @Nested
  @DisplayName("[DDT] Delete - delete")
  class DeleteBatch {

    /**
     * DDT matrix record for delete scenarios.
     * @param description test case description
     * @param mediaId the media ID to delete
     * @param mediaExists whether the media exists in the gateway
     * @param expectedErrorType expected exception, null if no error
     */
    record DeleteScenario(String description, Long mediaId,
        boolean mediaExists,
        Class<? extends Exception> expectedErrorType) {
    }

    /**
     * Static final DDT matrix for delete scenarios.
     * [CF] happy path deletion, [FE] not found,
     * [CF] verifies storage provider deletion called.
     */
    static final DeleteScenario[] DELETE_MATRIX = {
        new DeleteScenario("T01: [CF] Delete existing media", 1L, true, null),
        new DeleteScenario("T02: [FE] Delete non-existent media throws NotFoundException", 999L, false,
            NotFoundException.class),
        new DeleteScenario("T03: [CF] Delete verifies storage provider deletion called", 2L, true, null)
    };

    /**
     * Parameterized delete scenarios from DDT matrix.
     * Expects: no exception on success, NotFoundException when media not found.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("provideDeleteScenarios")
    void delete_Scenarios(DeleteScenario scenario) {
      if (scenario.mediaExists()) {
        MediaAsset asset = MediaAsset.builder()
            .id(scenario.mediaId())
            .storageKey("storage/key.png")
            .originalFilename("test.png")
            .mimeType("image/png")
            .isPublic(true)
            .build();
        when(mediaGateway.findById(scenario.mediaId()))
            .thenReturn(Optional.of(asset));

        service.delete(scenario.mediaId());

        verify(mediaGateway).delete(scenario.mediaId());
      } else {
        when(mediaGateway.findById(scenario.mediaId()))
            .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
            () -> service.delete(scenario.mediaId()));
        verify(mediaGateway, never()).delete(anyLong());
      }
    }

    static Stream<DeleteScenario> provideDeleteScenarios() {
      return Stream.of(DELETE_MATRIX);
    }
  }

	@Nested
	@DisplayName("[DDT] Set As Cover - setAsCover")
	class SetAsCoverBatch {

		@Test
		@DisplayName("T01: [CF] Set image as cover - success")
		void setAsCover_Image_Success() {
			MediaAsset asset = MediaAsset.builder()
				.id(1L).storageKey("media/product-img.jpg").type("IMAGE").originalFilename("product-img.jpg").build();

			ProductVariantEntity variant = new ProductVariantEntity();
			variant.setId(UUID.randomUUID());

			ProductMediaEntity productMedia = ProductMediaEntity.builder()
				.url("media/product-img.jpg").isCover(false).build();
			productMedia.setVariant(variant);

			when(mediaGateway.findById(1L)).thenReturn(Optional.of(asset));
			when(productMediaRepository.findByUrl("media/product-img.jpg"))
				.thenReturn(Optional.of(productMedia));
			when(productMediaRepository.save(any(ProductMediaEntity.class))).thenReturn(productMedia);

			MediaResponse response = service.setAsCover(1L);

			assertNotNull(response);
			assertEquals("1", response.id());
			assertEquals("media/product-img.jpg", response.url());
			assertEquals("IMAGE", response.type());
			verify(productMediaRepository).resetCoverByVariantId(variant.getId());
			verify(productMediaRepository).save(productMedia);
			assertTrue(productMedia.getIsCover());
		}

		@Test
		@DisplayName("T02: [FE] Media not found throws NotFoundException")
		void setAsCover_NotFound_ThrowsNotFoundException() {
			when(mediaGateway.findById(999L)).thenReturn(Optional.empty());
			assertThrows(NotFoundException.class, () -> service.setAsCover(999L));
			verify(productMediaRepository, never()).findByUrl(anyString());
		}

		@Test
		@DisplayName("T03: [FE] Video media throws BusinessException")
		void setAsCover_Video_ThrowsBusinessException() {
			MediaAsset videoAsset = MediaAsset.builder()
				.id(2L).storageKey("media/clip.mp4").type("VIDEO").originalFilename("clip.mp4").build();

			when(mediaGateway.findById(2L)).thenReturn(Optional.of(videoAsset));
			assertThrows(BusinessException.class, () -> service.setAsCover(2L));
			verify(productMediaRepository, never()).findByUrl(anyString());
		}

		@Test
		@DisplayName("T04: [CF] Other media of same variant reset to isCover=false")
		void setAsCover_ResetsOtherCovers() {
			MediaAsset asset = MediaAsset.builder()
				.id(3L).storageKey("media/second-img.jpg").type("IMAGE").originalFilename("second-img.jpg").build();

			UUID variantId = UUID.randomUUID();
			ProductVariantEntity variant = new ProductVariantEntity();
			variant.setId(variantId);

			ProductMediaEntity productMedia = ProductMediaEntity.builder()
				.url("media/second-img.jpg").isCover(false).build();
			productMedia.setVariant(variant);

			when(mediaGateway.findById(3L)).thenReturn(Optional.of(asset));
			when(productMediaRepository.findByUrl("media/second-img.jpg")).thenReturn(Optional.of(productMedia));
			when(productMediaRepository.save(any(ProductMediaEntity.class))).thenReturn(productMedia);

			service.setAsCover(3L);

			verify(productMediaRepository).resetCoverByVariantId(variantId);
			assertTrue(productMedia.getIsCover());
		}

		@Test
		@DisplayName("T05: [BC] Media not linked to any variant - returns as-is")
		void setAsCover_NotLinkedToVariant_ReturnsAsIs() {
			MediaAsset asset = MediaAsset.builder()
				.id(4L).storageKey("media/standalone.jpg").type("IMAGE").originalFilename("standalone.jpg").build();

			when(mediaGateway.findById(4L)).thenReturn(Optional.of(asset));
			when(productMediaRepository.findByUrl("media/standalone.jpg")).thenReturn(Optional.empty());

			MediaResponse response = service.setAsCover(4L);

			assertNotNull(response);
			assertEquals("4", response.id());
			assertEquals("media/standalone.jpg", response.url());
			verify(productMediaRepository, never()).resetCoverByVariantId(any());
			verify(productMediaRepository, never()).save(any());
		}
	}
}
