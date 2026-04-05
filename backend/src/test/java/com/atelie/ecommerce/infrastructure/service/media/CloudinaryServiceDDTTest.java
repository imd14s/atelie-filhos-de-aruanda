package com.atelie.ecommerce.infrastructure.service.media;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CloudinaryServiceDDTTest {

    @Mock
    private Cloudinary cloudinaryMock;

    @Mock
    private Uploader uploaderMock;

    @InjectMocks
    private CloudinaryService serviceConfigured;

    private CloudinaryService serviceNotConfigured;

    @BeforeEach
    void setUp() throws Exception {
        // Service with a valid URL will create a Cloudinary instance, we replace it with mock
        serviceConfigured = new CloudinaryService("cloudinary://dummy");
        Field f = CloudinaryService.class.getDeclaredField("cloudinary");
        f.setAccessible(true);
        f.set(serviceConfigured, cloudinaryMock);
        when(cloudinaryMock.uploader()).thenReturn(uploaderMock);

        // Service constructed with empty URL simulates not configured
        serviceNotConfigured = new CloudinaryService("");
    }

    // ========================================================================
    // SEÇÃO 1: Upload (CF, BC, FE)
    // ========================================================================
    @Nested
    @DisplayName("Upload de mídia")
    class UploadTests {
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideUploadScenarios")
        void upload_Scenarios(UploadScenario scenario) throws Exception {
            if (scenario.mockException != null) {
                when(uploaderMock.upload(any(byte[].class), anyMap()))
                        .thenThrow(scenario.mockException);
            } else if (scenario.mockResult != null) {
                when(uploaderMock.upload(any(byte[].class), anyMap()))
                        .thenReturn(scenario.mockResult);
            }

            if (scenario.service == Service.CONFIGURED) {
                if (scenario.expectException) {
                    assertThrows(MediaStorageException.class, () -> serviceConfigured.upload(scenario.inputBytes));
                } else {
                    String result = serviceConfigured.upload(scenario.inputBytes);
                    assertEquals(scenario.expectedUrl, result);
                }
            } else {
                // Not configured path returns placeholder URL regardless of input
                String result = serviceNotConfigured.upload(scenario.inputBytes);
                assertEquals("https://via.placeholder.com/150?text=Cloudinary+Not+Configured", result);
            }
        }

        static Stream<UploadScenario> provideUploadScenarios() {
            return Stream.of(
                    new UploadScenario("CF: upload byte[] sucesso", Service.CONFIGURED,
                            new byte[]{1,2,3},
                            Map.of("secure_url", "https://res.cloudinary.com/demo/image/upload/v1/file.jpg"),
                            null, false, "https://res.cloudinary.com/demo/image/upload/v1/file.jpg"),
                    new UploadScenario("BC: upload sem configuração", Service.NOT_CONFIGURED,
                            new byte[]{1,2,3}, null, null, false, null),
                    new UploadScenario("FE: upload IOException -> MediaStorageException", Service.CONFIGURED,
                            new byte[]{1,2,3}, null, new IOException("IO fail"), true, null)
            );
        }
    }

    // ========================================================================
    // SEÇÃO 2: Delete (CF, BC, FE)
    // ========================================================================
    @Nested
    @DisplayName("Deleção de recurso")
    class DeleteTests {
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideDeleteScenarios")
        void delete_Scenarios(DeleteScenario scenario) throws Exception {
            if (scenario.mockException != null) {
                when(uploaderMock.destroy(anyString(), anyMap()))
                        .thenThrow(scenario.mockException);
            } else if (scenario.mockResult != null) {
                when(uploaderMock.destroy(anyString(), anyMap()))
                        .thenReturn(scenario.mockResult);
            }

            if (scenario.service == Service.CONFIGURED) {
                String result = serviceConfigured.delete(scenario.publicId, scenario.resourceType);
                assertEquals(scenario.expectedResult, result);
            } else {
                String result = serviceNotConfigured.delete(scenario.publicId, scenario.resourceType);
                assertEquals("No-Op", result);
            }
        }

        static Stream<DeleteScenario> provideDeleteScenarios() {
            return Stream.of(
                    new DeleteScenario("CF: delete sucesso", Service.CONFIGURED, "abc123", "image",
                            Map.of("result", "ok"), null, "ok"),
                    new DeleteScenario("BC: delete sem configuração", Service.NOT_CONFIGURED, "abc123", "image",
                            null, null, null),
                    new DeleteScenario("FE: delete IOException -> error", Service.CONFIGURED, "abc123", "image",
                            null, new IOException("fail"), "error")
            );
        }
    }

    // ========================================================================
    // SEÇÃO 3: Utilitário (CF)
    // ========================================================================
    @Nested
    @DisplayName("Extração de publicId")
    class ExtractPublicIdTests {
        @Test
        @DisplayName("CF: extrai publicId corretamente")
        void extractPublicId() {
            String url = "https://res.cloudinary.com/dwkv9hnnk/image/upload/v12345/public_id.jpg";
            String id = serviceConfigured.extractPublicId(url);
            assertEquals("public_id", id);
        }
    }

    // ------------------------------------------------------------------------
    // Helper records
    // ------------------------------------------------------------------------
    enum Service { CONFIGURED, NOT_CONFIGURED }

    record UploadScenario(String description, Service service, byte[] inputBytes,
                         Map<String, Object> mockResult, IOException mockException,
                         boolean expectException, String expectedUrl) {}

    record DeleteScenario(String description, Service service, String publicId, String resourceType,
                         Map<String, Object> mockResult, IOException mockException,
                         String expectedResult) {}
}
