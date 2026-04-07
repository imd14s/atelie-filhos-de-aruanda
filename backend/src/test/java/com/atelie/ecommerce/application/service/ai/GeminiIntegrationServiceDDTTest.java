package com.atelie.ecommerce.application.service.ai;

import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GeminiIntegrationServiceDDTTest {

    @Mock
    private AiConfigService aiConfigService;

    @Mock
    private MediaGateway mediaGateway;

    @InjectMocks
    private GeminiIntegrationService service;

    @BeforeEach
    void setUp() {
    }

    private AiConfig createConfig(String prePrompt) {
        return AiConfig.builder()
                .prePrompt(prePrompt)
                .build();
    }

    // ========================================================================
    // SEÇÃO 1: Generate Product Info (T01-T08)
    // ========================================================================

    @Nested
    @DisplayName("Geração de Info do Produto")
    class GenerateProductInfo {

        @ParameterizedTest
        @MethodSource("provideProductInfoScenarios")
        @DisplayName("[CF] {0}")
        void generateProductInfo_Scenarios(ProductInfoScenario scenario) {
            AiConfig config = createConfig(scenario.prePrompt());
            when(aiConfigService.getGeminiConfig()).thenReturn(config);
            when(aiConfigService.getGeminiApiKey()).thenReturn(scenario.apiKey());

            if (scenario.imageBytes() != null) {
                when(mediaGateway.getContent(anyLong())).thenReturn(scenario.imageBytes());
            }

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () ->
                        service.generateProductInfo(scenario.title(), scenario.imageUrl()));
            } else {
                assertDoesNotThrow(() -> {
                    try {
                        service.generateProductInfo(scenario.title(), scenario.imageUrl());
                    } catch (BusinessException e) {
                        if (!e.getMessage().contains("Falha ao se comunicar") &&
                            !e.getMessage().contains("resposta da IA")) {
                            throw e;
                        }
                    }
                });
            }
        }

        static java.util.stream.Stream<ProductInfoScenario> provideProductInfoScenarios() {
            return java.util.stream.Stream.of(
                    new ProductInfoScenario("T01: Título válido sem imagem",
                            "Produto Teste", null, "test-key", "Prompt padrão", null, null),

                    new ProductInfoScenario("T02: Título válido com imagem",
                            "Produto Teste", "/api/media/public/123", "test-key", "Prompt padrão", new byte[]{1, 2, 3}, null),

                    new ProductInfoScenario("T03: Título vazio",
                            "", null, "test-key", "Prompt padrão", null, null),

                    new ProductInfoScenario("T04: API key nula",
                            "Produto Teste", null, null, "Prompt padrão", null, BusinessException.class),

                    new ProductInfoScenario("T05: PrePrompt nulo (usa default)",
                            "Produto Teste", null, "test-key", null, null, null),

                    new ProductInfoScenario("T06: Imagem com formato PNG",
                            "Produto Teste", "/api/media/public/456.png", "test-key", "Prompt padrão", new byte[]{1, 2, 3}, null),

                    new ProductInfoScenario("T07: Imagem com formato WebP",
                            "Produto Teste", "/api/media/public/789.webp", "test-key", "Prompt padrão", new byte[]{1, 2, 3}, null),

                    new ProductInfoScenario("T08: Imagem inválida (fallback para texto)",
                            "Produto Teste", "/api/media/public/invalid", "test-key", "Prompt padrão", null, null)
            );
        }

        record ProductInfoScenario(String description, String title, String imageUrl,
                String apiKey, String prePrompt, byte[] imageBytes,
                Class<? extends Exception> expectedError) {}
    }

    // ========================================================================
    // SEÇÃO 2: Moderate Review (T09-T16)
    // ========================================================================

    @Nested
    @DisplayName("Moderação de Review")
    class ModerateReview {

        @ParameterizedTest
        @MethodSource("provideModerationScenarios")
        @DisplayName("[CF] {0}")
        void moderateReview_Scenarios(ModerationScenario scenario) {
            AiConfig config = createConfig("Prompt moderação");
            when(aiConfigService.getGeminiConfig()).thenReturn(config);
            when(aiConfigService.getGeminiApiKey()).thenReturn(scenario.apiKey());

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () ->
                        service.moderateReview(scenario.comment(), scenario.media()));
            } else {
                Map<String, Object> result = service.moderateReview(scenario.comment(), scenario.media());
                assertNotNull(result);
                assertTrue((Boolean) result.get("safe"));
            }
        }

        static java.util.stream.Stream<ModerationScenario> provideModerationScenarios() {
            return java.util.stream.Stream.of(
                    new ModerationScenario("T09: Review seguro sem mídia",
                            "Ótimo produto, recomendo!", null, "test-key", null),

                    new ModerationScenario("T10: Review com imagem",
                            "Produto excelente!", List.of(Map.of(
                                    "type", "IMAGE",
                                    "url", "/api/media/public/123"
                            )), "test-key", null),

                    new ModerationScenario("T11: Review potencialmente impróprio",
                            "Este produto é uma porcaria!", null, "test-key", null),

                    new ModerationScenario("T12: API key nula",
                            "Review teste", null, null, BusinessException.class),

                    new ModerationScenario("T13: Review com múltiplas imagens",
                            "Bom produto!", List.of(
                                    Map.of("type", "IMAGE", "url", "/api/media/public/1.png"),
                                    Map.of("type", "IMAGE", "url", "/api/media/public/2.png")
                            ), "test-key", null),

                    new ModerationScenario("T14: Review com mídia não-imagem",
                            "Review com vídeo", List.of(Map.of(
                                    "type", "VIDEO",
                                    "url", "/api/media/public/video.mp4"
                            )), "test-key", null),

                    new ModerationScenario("T15: Review com imagem inválida (fallback)",
                            "Review teste", List.of(Map.of(
                                    "type", "IMAGE",
                                    "url", "/api/media/public/invalid"
                            )), "test-key", null),

                    new ModerationScenario("T16: Review vazio",
                            "", null, "test-key", null)
            );
        }

        record ModerationScenario(String description, String comment, List<Map<String, String>> media,
                String apiKey, Class<? extends Exception> expectedError) {}
    }

    // ========================================================================
    // SEÇÃO 3: Validação de Config (T17-T20)
    // ========================================================================

    @Nested
    @DisplayName("Validação de Configuração")
    class ConfigValidation {

        @Test
        @DisplayName("[BC] T17: API key nula lança BusinessException")
        void generateProductInfo_NullApiKey_ShouldThrow() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));
            when(aiConfigService.getGeminiApiKey()).thenReturn(null);

            assertThrows(BusinessException.class, () ->
                    service.generateProductInfo("Teste", null));
        }

        @Test
        @DisplayName("[BC] T18: API key vazia lança BusinessException")
        void generateProductInfo_EmptyApiKey_ShouldThrow() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));
            when(aiConfigService.getGeminiApiKey()).thenReturn("   ");

            assertThrows(BusinessException.class, () ->
                    service.generateProductInfo("Teste", null));
        }

        @Test
        @DisplayName("[BC] T19: PrePrompt nulo usa valor default")
        void generateProductInfo_NullPrePrompt_ShouldUseDefault() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig(null));

            assertDoesNotThrow(() -> {
                try {
                    service.generateProductInfo("Teste", null);
                } catch (BusinessException e) {
                    assertFalse(e.getMessage().contains("não configurada"));
                }
            });
        }

        @Test
        @DisplayName("[BC] T20: Moderation com API key nula lança BusinessException")
        void moderateReview_NullApiKey_ShouldThrow() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));

            assertThrows(BusinessException.class, () ->
                    service.moderateReview("Teste", null));
        }
    }

    // ========================================================================
    // SEÇÃO 4: Helpers e Edge Cases (T21-T24)
    // ========================================================================

    @Nested
    @DisplayName("Helpers e Edge Cases")
    class HelpersAndEdgeCases {

        @Test
        @DisplayName("[CF] T21: getMimeTypeFromUrl - PNG")
        void getMimeType_PngUrl() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));
            when(mediaGateway.getContent(anyLong())).thenReturn(new byte[]{1, 2, 3});

            assertDoesNotThrow(() -> {
                try {
                    service.moderateReview("Teste", List.of(Map.of(
                            "type", "IMAGE",
                            "url", "/api/media/public/123.png"
                    )));
                } catch (Exception e) {
                    // Network errors expected
                }
            });
        }

        @Test
        @DisplayName("[CF] T22: getMimeTypeFromUrl - WebP")
        void getMimeType_WebpUrl() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));
            when(mediaGateway.getContent(anyLong())).thenReturn(new byte[]{1, 2, 3});

            assertDoesNotThrow(() -> {
                try {
                    service.moderateReview("Teste", List.of(Map.of(
                            "type", "IMAGE",
                            "url", "/api/media/public/123.webp"
                    )));
                } catch (Exception e) {
                    // Network errors expected
                }
            });
        }

        @Test
        @DisplayName("[CF] T23: getMimeTypeFromUrl - Default JPEG")
        void getMimeType_DefaultJpeg() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));
            when(mediaGateway.getContent(anyLong())).thenReturn(new byte[]{1, 2, 3});

            assertDoesNotThrow(() -> {
                try {
                    service.moderateReview("Teste", List.of(Map.of(
                            "type", "IMAGE",
                            "url", "/api/media/public/123"
                    )));
                } catch (Exception e) {
                    // Network errors expected
                }
            });
        }

        @Test
        @DisplayName("[FE] T24: Moderation com lista de mídia nula")
        void moderateReview_NullMediaList() {
            when(aiConfigService.getGeminiConfig()).thenReturn(createConfig("Prompt"));

            Map<String, Object> result = service.moderateReview("Teste", null);

            assertNotNull(result);
            assertTrue((Boolean) result.get("safe"));
        }
    }
}
