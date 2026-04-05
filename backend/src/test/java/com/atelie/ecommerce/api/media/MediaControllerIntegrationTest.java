package com.atelie.ecommerce.api.media;

import com.atelie.ecommerce.application.service.media.MediaApplicationService;
import com.atelie.ecommerce.api.media.dto.MediaResponse;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MediaController.class)
class MediaControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MediaApplicationService mediaService;

    @Nested
    @DisplayName("Upload de Mídia")
    class UploadMedia {

        @ParameterizedTest
        @MethodSource("provideUploadScenarios")
        @DisplayName("[MEDIA] {0}")
        void upload_Scenarios(UploadScenario scenario) throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                "file",
                scenario.filename(),
                scenario.contentType(),
                scenario.content()
            );

            if (scenario.uploadSuccess) {
                MediaAsset asset = mock(MediaAsset.class);
                when(asset.getId()).thenReturn(1L);
                when(asset.getStorageKey()).thenReturn("media/" + scenario.filename());
                when(asset.getType()).thenReturn(scenario.contentType());
                when(asset.getOriginalFilename()).thenReturn(scenario.filename());
                when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(asset);
            } else {
                when(mediaService.upload(any(), any(), anyBoolean()))
                    .thenThrow(scenario.exception);
            }

            var request = multipart("/api/media")
                .file(file)
                .param("category", scenario.category != null ? scenario.category : "")
                .param("public", String.valueOf(scenario.isPublic));

            mockMvc.perform(request).andExpect(scenario.expectedStatus);
        }

        static Stream<UploadScenario> provideUploadScenarios() {
            return Stream.of(
                new UploadScenario("T01: Upload JPEG", "img.jpg", "image/jpeg", "data".getBytes(), "images", false, true, null, status().isCreated()),
                new UploadScenario("T02: Upload PNG", "img.png", "image/png", "data".getBytes(), "images", false, true, null, status().isCreated()),
                new UploadScenario("T03: Tipo inválido", "bad.exe", "application/octet-stream", "bad".getBytes(), null, false, false, new RuntimeException("Tipo não permitido"), status().isBadRequest())
            );
        }

        record UploadScenario(String description, String filename, String contentType, byte[] content,
                             String category, boolean isPublic, boolean uploadSuccess,
                             Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
    }

    @Nested
    @DisplayName("Download de Mídia Pública")
    class DownloadMedia {

        @ParameterizedTest
        @MethodSource("provideDownloadScenarios")
        @DisplayName("[MEDIA] {0}")
        void download_Scenarios(DownloadScenario scenario) throws Exception {
            if (scenario.urlFound) {
                when(mediaService.getUrl(scenario.mediaId)).thenReturn(Optional.of("https://cdn.example.com/" + scenario.filename));
            } else {
                when(mediaService.getUrl(scenario.mediaId)).thenReturn(Optional.empty());
            }

            mockMvc.perform(get("/api/media/public/" + scenario.filename))
                .andExpect(scenario.expectedStatus);
        }

        static Stream<DownloadScenario> provideDownloadScenarios() {
            return Stream.of(
                new DownloadScenario("T04: Download encontrado", 1L, "1.jpg", true, status().isFound()),
                new DownloadScenario("T05: Download não encontrado", 999L, "999.png", false, status().isNotFound())
            );
        }

        record DownloadScenario(String description, long mediaId, String filename, boolean urlFound,
                              org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
    }
}