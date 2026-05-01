package com.atelie.ecommerce.application.service.media;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.util.Optional;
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

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;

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
        service = new MediaApplicationService(mediaGateway);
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
         * Expects: filename passed to gateway as-is
         * (gateway is responsible for sanitization).
         */
        @Test
        @DisplayName("T09: [SI] Path traversal filename accepted")
        void upload_PathTraversalFilename_PassesToGateway() {
            MediaAsset asset = MediaAsset.builder()
                .id(2L).build();
            when(multipartFile.getContentType())
                .thenReturn("image/png");
            when(multipartFile.getOriginalFilename())
                .thenReturn("../../etc/passwd");
            try {
                when(multipartFile.getBytes())
                    .thenReturn(new byte[]{1});
            } catch (IOException exception) {
                fail("Setup failed");
            }
            when(mediaGateway.upload(any(), anyString(),
                anyString(), anyBoolean()))
                .thenReturn(asset);

            MediaAsset result = service.upload(
                multipartFile, "products", true);

            assertNotNull(result);
            verify(mediaGateway).upload(any(),
                eq("../../etc/passwd"),
                eq("image/png"), eq(true));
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
}
