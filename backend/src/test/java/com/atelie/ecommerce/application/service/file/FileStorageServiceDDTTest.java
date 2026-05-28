package com.atelie.ecommerce.application.service.file;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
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
 * DDT tests for FileStorageService.
 * Covers: [CF] Happy Path, [FE] Domain Failure,
 * [FI] Infra Failure, [SD] Security Data.
 * Follows data-driven methodology with static final matrices.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FileStorageServiceDDTTest {

    @Mock
    private MediaGateway mediaGateway;

    @Mock
    private MultipartFile multipartFile;

    private FileStorageService service;

    /**
     * Security level classification for test scenarios.
     */
    enum SecurityLevel { LOW, MEDIUM, HIGH }

    /**
     * DDT matrix record for save file scenarios.
     * @param description test case description
     * @param contentType MIME type of the file
     * @param filename original filename
     * @param expectedErrorType expected exception, null if no error
     * @param securityLevel security risk classification
     */
    record SaveScenario(String description, String contentType,
            String filename,
            Class<? extends Exception> expectedErrorType,
            SecurityLevel securityLevel) {
    }

    /**
     * Static final DDT matrix for save file scenarios.
     * [CF] valid saves, [FI] IO failure, [SD] path check.
     */
    static final SaveScenario[] SAVE_MATRIX = {
        new SaveScenario("T01: [CF] Save image/png file",
            "image/png", "photo.png",
            null, SecurityLevel.LOW),
        new SaveScenario("T02: [CF] Save image/jpeg file",
            "image/jpeg", "picture.jpg",
            null, SecurityLevel.LOW),
        new SaveScenario("T03: [CF] Save application/pdf file",
            "application/pdf", "document.pdf",
            null, SecurityLevel.LOW),
        new SaveScenario("T04: [FI] IO error reading bytes",
            "image/png", "broken.png",
            MediaStorageException.class, SecurityLevel.MEDIUM),
        new SaveScenario("T05: [SD] Saved file returns public URL",
            "image/png", "public.png",
            null, SecurityLevel.MEDIUM)
    };

    @BeforeEach
    void setUp() {
        service = new FileStorageService(mediaGateway);
    }

    // ==================== SAVE FILE TESTS ====================

    @Nested
    @DisplayName("[DDT] Save File - saveFile")
    class SaveFileBatch {

        /**
         * Parameterized save file scenarios from DDT matrix.
         * Expects: public URL returned on success, exception on failure.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideSaveScenarios")
        void saveFile_Scenarios(SaveScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                .id(1L)
                .storageKey("key/" + scenario.filename())
                .originalFilename(scenario.filename())
                .mimeType(scenario.contentType())
                .isPublic(true)
                .build();

            when(multipartFile.getContentType())
                .thenReturn(scenario.contentType());
            when(multipartFile.getOriginalFilename())
                .thenReturn(scenario.filename());

            if (scenario.expectedErrorType() == null) {
                try {
                    when(multipartFile.getBytes())
                        .thenReturn(new byte[]{1, 2, 3});
                } catch (IOException exception) {
                    fail("Setup failed");
                }
                when(mediaGateway.upload(any(byte[].class),
                    eq(scenario.filename()),
                    eq(scenario.contentType()), eq(true)))
                    .thenReturn(asset);

                String result = service.saveFile(multipartFile);

                assertNotNull(result);
                assertTrue(result.startsWith("/api/media/public/"));
            } else if (scenario.expectedErrorType()
                    == MediaStorageException.class) {
                try {
                    when(multipartFile.getBytes())
                        .thenThrow(new IOException("Disk error"));
                } catch (IOException exception) {
                    fail("Setup failed");
                }

                assertThrows(MediaStorageException.class,
                    () -> service.saveFile(multipartFile));
            }
        }

        static Stream<SaveScenario> provideSaveScenarios() {
            return Stream.of(SAVE_MATRIX);
        }

        /**
         * [CF] Tests that saveFile always uses public access.
         * Expects: isPublic=true passed to gateway.
         */
        @Test
        @DisplayName("T06: [CF] SaveFile uses public access")
        void saveFile_AlwaysPublic_PassesTrueToGateway() {
            MediaAsset asset = MediaAsset.builder()
                .id(2L).build();
            when(multipartFile.getContentType())
                .thenReturn("image/png");
            when(multipartFile.getOriginalFilename())
                .thenReturn("test.png");
            try {
                when(multipartFile.getBytes())
                    .thenReturn(new byte[]{1});
            } catch (IOException exception) {
                fail("Setup failed");
            }
            when(mediaGateway.upload(any(), anyString(),
                anyString(), eq(true)))
                .thenReturn(asset);

            String result = service.saveFile(multipartFile);

            assertNotNull(result);
            verify(mediaGateway).upload(
                any(), anyString(), anyString(), eq(true));
        }

        /**
         * [FE] Tests saveFile with null multipart file.
         * Expects: NullPointerException thrown.
         */
        @Test
        @DisplayName("T07: [FE] SaveFile null file throws NPE")
        void saveFile_NullFile_ThrowsException() {
            assertThrows(NullPointerException.class,
                () -> service.saveFile(null));
        }
    }
}
