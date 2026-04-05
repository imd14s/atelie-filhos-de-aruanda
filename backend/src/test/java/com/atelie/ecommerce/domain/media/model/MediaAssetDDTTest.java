package com.atelie.ecommerce.domain.media.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MediaAssetDDTTest {

    @Nested
    @DisplayName("Criação de MediaAsset")
    class CreateMediaAsset {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidMediaAsset(MediaAssetScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .id(scenario.id())
                    .storageKey(scenario.storageKey())
                    .originalFilename(scenario.originalFilename())
                    .mimeType(scenario.mimeType())
                    .sizeBytes(scenario.sizeBytes())
                    .isPublic(scenario.isPublic())
                    .type(scenario.type())
                    .createdAt(scenario.createdAt())
                    .build();

            assertEquals(scenario.id(), asset.getId());
            assertEquals(scenario.storageKey(), asset.getStorageKey());
            assertEquals(scenario.originalFilename(), asset.getOriginalFilename());
            assertEquals(scenario.mimeType(), asset.getMimeType());
            assertEquals(scenario.sizeBytes(), asset.getSizeBytes());
            assertEquals(scenario.isPublic(), asset.isPublic());
            assertEquals(scenario.type(), asset.getType());
            assertEquals(scenario.createdAt(), asset.getCreatedAt());
        }

        static Stream<MediaAssetScenario> provideValidScenarios() {
            return Stream.of(
                    new MediaAssetScenario("T01: Imagem JPEG válida",
                            1L, "media/photo.jpg", "photo.jpg", "image/jpeg", 1024L, true, "IMAGE", Instant.now()),

                    new MediaAssetScenario("T02: Vídeo MP4 válido",
                            2L, "media/video.mp4", "video.mp4", "video/mp4", 1024L * 100, false, "VIDEO", Instant.now()),

                    new MediaAssetScenario("T03: Imagem PNG pública",
                            3L, "media/image.png", "image.png", "image/png", 2048L, true, "IMAGE", Instant.now())
            );
        }

        record MediaAssetScenario(String description, Long id, String storageKey, String originalFilename,
                                   String mimeType, Long sizeBytes, boolean isPublic, String type, Instant createdAt) {}
    }

    @Nested
    @DisplayName("Validação de Tipo de Mídia")
    class MediaTypeValidation {

        @ParameterizedTest
        @MethodSource("provideMediaTypeScenarios")
        @DisplayName("[BC] {0}")
        void validateMediaType(MediaTypeScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .type(scenario.type())
                    .build();
            assertEquals(scenario.type(), asset.getType());
        }

        static Stream<MediaTypeScenario> provideMediaTypeScenarios() {
            return Stream.of(
                    new MediaTypeScenario("T04: Tipo IMAGE", "IMAGE"),
                    new MediaTypeScenario("T05: Tipo VIDEO", "VIDEO"),
                    new MediaTypeScenario("T06: Tipo nulo", null),
                    new MediaTypeScenario("T07: Tipo inválido", "DOCUMENT"),
                    new MediaTypeScenario("T08: Tipo vazio", ""),
                    new MediaTypeScenario("T09: Tipo minúsculo", "image")
            );
        }

        record MediaTypeScenario(String description, String type) {}
    }

    @Nested
    @DisplayName("Validação de MIME Type")
    class MimeTypeValidation {

        @ParameterizedTest
        @MethodSource("provideMimeTypeScenarios")
        @DisplayName("[BC] {0}")
        void validateMimeType(MimeTypeScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .mimeType(scenario.mimeType())
                    .build();
            assertEquals(scenario.mimeType(), asset.getMimeType());
        }

        static Stream<MimeTypeScenario> provideMimeTypeScenarios() {
            return Stream.of(
                    new MimeTypeScenario("T10: JPEG image", "image/jpeg"),
                    new MimeTypeScenario("T11: PNG image", "image/png"),
                    new MimeTypeScenario("T12: GIF image", "image/gif"),
                    new MimeTypeScenario("T13: WebP image", "image/webp"),
                    new MimeTypeScenario("T14: MP4 video", "video/mp4"),
                    new MimeTypeScenario("T15: MIME type nulo", null),
                    new MimeTypeScenario("T16: MIME type vazio", ""),
                    new MimeTypeScenario("T17: MIME type inválido", "application/x-executable")
            );
        }

        record MimeTypeScenario(String description, String mimeType) {}
    }

    @Nested
    @DisplayName("Validação de Tamanho")
    class SizeValidation {

        @ParameterizedTest
        @MethodSource("provideSizeScenarios")
        @DisplayName("[BC] {0}")
        void validateSize(SizeScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .sizeBytes(scenario.sizeBytes())
                    .build();
            assertEquals(scenario.sizeBytes(), asset.getSizeBytes());
        }

        static Stream<SizeScenario> provideSizeScenarios() {
            return Stream.of(
                    new SizeScenario("T18: Tamanho zero", 0L),
                    new SizeScenario("T19: Tamanho mínimo (1 byte)", 1L),
                    new SizeScenario("T20: Tamanho médio (1MB)", 1024L * 1024),
                    new SizeScenario("T21: Tamanho grande (100MB)", 100L * 1024 * 1024),
                    new SizeScenario("T22: Tamanho muito grande (1GB)", 1024L * 1024 * 1024),
                    new SizeScenario("T23: Tamanho negativo", -1L),
                    new SizeScenario("T24: Tamanho nulo", null)
            );
        }

        record SizeScenario(String description, Long sizeBytes) {}
    }

    @Nested
    @DisplayName("Validação de isPublic")
    class PublicFlagValidation {

        @Test
        @DisplayName("[CF] T25: isPublic true")
        void isPublicTrue() {
            MediaAsset asset = MediaAsset.builder().isPublic(true).build();
            assertTrue(asset.isPublic());
        }

        @Test
        @DisplayName("[CF] T26: isPublic false")
        void isPublicFalse() {
            MediaAsset asset = MediaAsset.builder().isPublic(false).build();
            assertFalse(asset.isPublic());
        }
    }

    @Nested
    @DisplayName("Validação de storageKey")
    class StorageKeyValidation {

        @ParameterizedTest
        @MethodSource("provideStorageKeyScenarios")
        @DisplayName("[BC] {0}")
        void validateStorageKey(StorageKeyScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .storageKey(scenario.storageKey())
                    .build();
            assertEquals(scenario.storageKey(), asset.getStorageKey());
        }

        static Stream<StorageKeyScenario> provideStorageKeyScenarios() {
            return Stream.of(
                    new StorageKeyScenario("T27: Path válido", "media/photo.jpg"),
                    new StorageKeyScenario("T28: Path com subdiretórios", "2024/01/15/photo.jpg"),
                    new StorageKeyScenario("T29: Path nulo", null),
                    new StorageKeyScenario("T30: Path vazio", ""),
                    new StorageKeyScenario("T31: Path muito longo", generateLongPath(500))
            );
        }

        private static String generateLongPath(int length) {
            return "folder/".repeat(length / 7) + "file.jpg";
        }

        record StorageKeyScenario(String description, String storageKey) {}
    }

    @Nested
    @DisplayName("Validação de originalFilename")
    class FilenameValidation {

        @ParameterizedTest
        @MethodSource("provideFilenameScenarios")
        @DisplayName("[BC] {0}")
        void validateFilename(FilenameScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .originalFilename(scenario.filename())
                    .build();
            assertEquals(scenario.filename(), asset.getOriginalFilename());
        }

        static Stream<FilenameScenario> provideFilenameScenarios() {
            return Stream.of(
                    new FilenameScenario("T32: Nome simples", "photo.jpg"),
                    new FilenameScenario("T33: Nome com espaços", "my photo.jpg"),
                    new FilenameScenario("T34: Nome com acentos", "foto_ação.jpg"),
                    new FilenameScenario("T35: Nome com emoji", "📷photo.jpg"),
                    new FilenameScenario("T36: Extensão maiúscula", "PHOTO.JPG"),
                    new FilenameScenario("T37: Múltiplas extensões", "photo.tar.gz"),
                    new FilenameScenario("T38: Nome nulo", null),
                    new FilenameScenario("T39: Path traversal attempt", "../../../etc/passwd"),
                    new FilenameScenario("T40: Null byte injection", "photo.jpg\u0000.exe")
            );
        }

        record FilenameScenario(String description, String filename) {}
    }

    @Nested
    @DisplayName("Segurança - XSS e Injection")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI] {0}")
        void securityTests(SecurityScenario scenario) {
            MediaAsset asset = MediaAsset.builder()
                    .originalFilename(scenario.value())
                    .storageKey(scenario.value())
                    .mimeType(scenario.value())
                    .build();

            assertEquals(scenario.value(), asset.getOriginalFilename());
            assertEquals(scenario.value(), asset.getStorageKey());
            assertEquals(scenario.value(), asset.getMimeType());
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                    new SecurityScenario("T41: XSS script tag", "<script>alert('xss')</script>"),
                    new SecurityScenario("T42: XSS img onerror", "<img src=x onerror=alert(1)>"),
                    new SecurityScenario("T43: SQL injection", "' OR '1'='1"),
                    new SecurityScenario("T44: Path traversal", "../../../etc/passwd"),
                    new SecurityScenario("T45: Null byte injection", "image.jpg\u0000.exe"),
                    new SecurityScenario("T46: Double extension", "image.jpg.php")
            );
        }

        record SecurityScenario(String description, String value) {}
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("[BC] T47: Todos os campos nulos")
        void allFieldsNull() {
            MediaAsset asset = MediaAsset.builder().build();

            assertNull(asset.getId());
            assertNull(asset.getStorageKey());
            assertNull(asset.getOriginalFilename());
            assertNull(asset.getMimeType());
            assertNull(asset.getSizeBytes());
            assertFalse(asset.isPublic());
            assertNull(asset.getType());
            assertNull(asset.getCreatedAt());
        }

        @Test
        @DisplayName("[BC] T48: ID máximo")
        void maxId() {
            MediaAsset asset = MediaAsset.builder().id(Long.MAX_VALUE).build();
            assertEquals(Long.MAX_VALUE, asset.getId());
        }

        @Test
        @DisplayName("[BC] T49: Timestamps")
        void timestamps() {
            Instant now = Instant.now();
            MediaAsset asset = MediaAsset.builder().createdAt(now).build();
            assertEquals(now, asset.getCreatedAt());
        }

        @Test
        @DisplayName("[CF] T50: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            MediaAsset asset1 = MediaAsset.builder()
                    .id(1L)
                    .type("IMAGE")
                    .build();

            MediaAsset asset2 = MediaAsset.builder()
                    .id(2L)
                    .type("VIDEO")
                    .build();

            assertNotEquals(asset1.getId(), asset2.getId());
            assertNotEquals(asset1.getType(), asset2.getType());
        }

        @Test
        @DisplayName("[CF] T51: toString não lança exceção")
        void toStringWorks() {
            MediaAsset asset = MediaAsset.builder()
                    .id(1L)
                    .storageKey("media/test.jpg")
                    .originalFilename("test.jpg")
                    .build();

            String result = asset.toString();
            assertNotNull(result);
            assertTrue(result.contains("test.jpg"));
        }

        @Test
        @DisplayName("[CF] T52: equals e hashCode funcionam")
        void equalsAndHashCode() {
            MediaAsset asset1 = MediaAsset.builder().id(1L).storageKey("a").build();
            MediaAsset asset2 = MediaAsset.builder().id(1L).storageKey("a").build();
            MediaAsset asset3 = MediaAsset.builder().id(1L).storageKey("b").build();

            assertEquals(asset1, asset2);
            assertEquals(asset1.hashCode(), asset2.hashCode());
            assertNotEquals(asset1, asset3);
        }
    }
}