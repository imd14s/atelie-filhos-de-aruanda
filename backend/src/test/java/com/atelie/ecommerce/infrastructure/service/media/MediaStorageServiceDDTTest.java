package com.atelie.ecommerce.infrastructure.service.media;

import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType;
import com.atelie.ecommerce.infrastructure.persistence.media.mapper.MediaPersistenceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MediaStorageServiceDDTTest {

    @Mock
    private JpaMediaAssetRepository repo;

    @Mock
    private CloudinaryService cloudinaryService;

    @Mock
    private MediaPersistenceMapper mapper;

    @Mock
    private Environment env;

    @InjectMocks
    private MediaStorageService service;

    @BeforeEach
    void setUp() {
        when(env.getProperty("MAX_UPLOAD_MB")).thenReturn("50");
        when(env.getProperty("ALLOWED_IMAGE_MIME")).thenReturn("image/png,image/jpeg,image/webp,video/mp4");
        ReflectionTestUtils.setField(service, "maxUploadBytes", 50L * 1024L * 1024L);
        ReflectionTestUtils.setField(service, "allowedImageMime", 
                java.util.Arrays.asList("image/png", "image/jpeg", "image/webp", "video/mp4"));
    }

    @Nested
    @DisplayName("Upload de Imagem")
    class UploadImage {

        @ParameterizedTest
        @MethodSource("provideUploadScenarios")
        @DisplayName("[CF] {0}")
        void uploadImage_Scenarios(UploadScenario scenario) throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication auth = scenario.isAdmin() 
                    ? new UsernamePasswordAuthenticationToken("admin", null, 
                            java.util.List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                    : new UsernamePasswordAuthenticationToken("user", null, java.util.List.of());
            when(securityContext.getAuthentication()).thenReturn(auth);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(scenario.isEmpty());
            when(file.getSize()).thenReturn(scenario.fileSize());
            when(file.getContentType()).thenReturn(scenario.mimeType());
            when(file.getOriginalFilename()).thenReturn("test." + scenario.extension());
            when(file.getBytes()).thenReturn(new byte[100]);

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () -> service.storeImage(file));
                return;
            }

            when(cloudinaryService.upload(any(MultipartFile.class))).thenReturn(scenario.expectedUrl());

            String result = service.storeImage(file);

            assertEquals(scenario.expectedUrl(), result);
            verify(cloudinaryService).upload(file);
        }

        static java.util.stream.Stream<UploadScenario> provideUploadScenarios() {
            return java.util.stream.Stream.of(
                    new UploadScenario("T01: Upload imagem PNG válido", false, 1024L, 
                            "image/png", "png", false, "https://cloudinary.com/test.png", null),

                    new UploadScenario("T02: Upload imagem JPEG válido", false, 2048L, 
                            "image/jpeg", "jpg", false, "https://cloudinary.com/test.jpg", null),

                    new UploadScenario("T03: Upload imagem WEBP válido", false, 5120L, 
                            "image/webp", "webp", false, "https://cloudinary.com/test.webp", null),

                    new UploadScenario("T04: Upload video MP4 válido", false, 10240L, 
                            "video/mp4", "mp4", false, "https://cloudinary.com/test.mp4", null),

                    new UploadScenario("T05: Upload por ADMIN ignora validação de MIME", 
                            false, 1024L, "application/octet-stream", "bin", true, 
                            "https://cloudinary.com/test.bin", null),

                    new UploadScenario("T06: Arquivo vazio rejeitado", true, 0L, 
                            "image/png", "png", false, null, IllegalArgumentException.class),

                    new UploadScenario("T07: Arquivo excede tamanho máximo", false, 
                            60L * 1024L * 1024L, "image/png", "png", false, null, 
                            IllegalArgumentException.class),

                    new UploadScenario("T08: MIME type não permitido", false, 1024L, 
                            "application/pdf", "pdf", false, null, IllegalArgumentException.class),

                    new UploadScenario("T09: MIME type null rejeitado", false, 1024L, 
                            null, "bin", false, null, IllegalArgumentException.class)
            );
        }

        record UploadScenario(String description, boolean isEmpty, long fileSize, 
                String mimeType, String extension, boolean isAdmin, 
                String expectedUrl, Class<? extends Exception> expectedError) {}
    }

    @Nested
    @DisplayName("Upload Completo com Persistência")
    class UploadWithPersistence {

        @Test
        @DisplayName("[CF] T10: Upload de imagem persiste corretamente")
        void upload_WithValidFile_ShouldPersist() throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(null);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getSize()).thenReturn(1024L);
            when(file.getContentType()).thenReturn("image/png");
            when(file.getOriginalFilename()).thenReturn("photo.png");
            when(file.getBytes()).thenReturn(new byte[100]);

            when(cloudinaryService.upload(any(MultipartFile.class)))
                    .thenReturn("https://cloudinary.com/photo.png");

            MediaAssetEntity savedEntity = new MediaAssetEntity();
            savedEntity.setId(1L);
            savedEntity.setStorageKey("https://cloudinary.com/photo.png");
            savedEntity.setMimeType("image/png");
            savedEntity.setSizeBytes(1024L);

            when(repo.findByStorageKey(anyString())).thenReturn(Optional.empty());
            when(repo.save(any(MediaAssetEntity.class))).thenReturn(savedEntity);

            MediaAsset domainAsset = mock(MediaAsset.class);
            when(mapper.toDomain(any(MediaAssetEntity.class))).thenReturn(domainAsset);

            MediaAsset result = service.upload(file, "products", true);

            assertNotNull(result);
            verify(repo).save(any(MediaAssetEntity.class));
        }

        @Test
        @DisplayName("[CF] T11: Upload reutiliza asset existente")
        void upload_ExistingAsset_ShouldReuse() throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(null);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getSize()).thenReturn(1024L);
            when(file.getContentType()).thenReturn("image/jpeg");
            when(file.getOriginalFilename()).thenReturn("existing.jpg");
            when(file.getBytes()).thenReturn(new byte[100]);

            String existingUrl = "https://cloudinary.com/existing.jpg";
            when(cloudinaryService.upload(any(MultipartFile.class))).thenReturn(existingUrl);

            MediaAssetEntity existingEntity = new MediaAssetEntity();
            existingEntity.setId(42L);
            existingEntity.setStorageKey(existingUrl);
            when(repo.findByStorageKey(existingUrl)).thenReturn(Optional.of(existingEntity));

            MediaAsset domainAsset = mock(MediaAsset.class);
            when(mapper.toDomain(existingEntity)).thenReturn(domainAsset);

            MediaAsset result = service.upload(file, "products", true);

            assertNotNull(result);
            verify(repo, never()).save(any(MediaAssetEntity.class));
        }

        @Test
        @DisplayName("[CF] T12: Upload de vídeo classifica corretamente")
        void upload_Video_ShouldClassifyAsVideo() throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(null);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getSize()).thenReturn(10240L);
            when(file.getContentType()).thenReturn("video/mp4");
            when(file.getOriginalFilename()).thenReturn("video.mp4");
            when(file.getBytes()).thenReturn(new byte[100]);

            when(cloudinaryService.upload(any(MultipartFile.class)))
                    .thenReturn("https://cloudinary.com/video.mp4");

            when(repo.findByStorageKey(anyString())).thenReturn(Optional.empty());
            when(repo.save(any(MediaAssetEntity.class))).thenAnswer(inv -> {
                MediaAssetEntity entity = inv.getArgument(0);
                assertEquals(MediaAssetType.VIDEO, entity.getType());
                return entity;
            });

            MediaAsset domainAsset = mock(MediaAsset.class);
            when(mapper.toDomain(any(MediaAssetEntity.class))).thenReturn(domainAsset);

            service.upload(file, "videos", true);

            verify(repo).save(argThat(entity -> 
                    entity.getType() == MediaAssetType.VIDEO));
        }
    }

    @Nested
    @DisplayName("Busca e Carregamento")
    class FindAndLoad {

        @Test
        @DisplayName("[CF] T13: Buscar mídia por ID existente")
        void findById_Existing_ShouldReturn() {
            MediaAssetEntity entity = new MediaAssetEntity();
            entity.setId(1L);
            entity.setStorageKey("https://cloudinary.com/test.png");

            when(repo.findById(1L)).thenReturn(Optional.of(entity));

            MediaAsset domainAsset = mock(MediaAsset.class);
            when(mapper.toDomain(entity)).thenReturn(domainAsset);

            Optional<MediaAsset> result = service.findById(1L);

            assertTrue(result.isPresent());
            verify(repo).findById(1L);
        }

        @Test
        @DisplayName("[BC] T14: Buscar mídia por ID inexistente")
        void findById_NotFound_ShouldReturnEmpty() {
            when(repo.findById(999L)).thenReturn(Optional.empty());

            Optional<MediaAsset> result = service.findById(999L);

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("[CF] T15: Obter URL por ID")
        void getUrl_Existing_ShouldReturn() {
            MediaAssetEntity entity = new MediaAssetEntity();
            entity.setStorageKey("https://cloudinary.com/test.png");

            when(repo.findById(1L)).thenReturn(Optional.of(entity));

            Optional<String> result = service.getUrl(1L);

            assertTrue(result.isPresent());
            assertEquals("https://cloudinary.com/test.png", result.get());
        }

        @Test
        @DisplayName("[BC] T16: Obter URL de mídia inexistente")
        void getUrl_NotFound_ShouldReturnEmpty() {
            when(repo.findById(999L)).thenReturn(Optional.empty());

            Optional<String> result = service.getUrl(999L);

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Deleção")
    class Delete {

        @Test
        @DisplayName("[CF] T17: Deletar mídia por ID remove do storage e BD")
        void deleteById_Existing_ShouldRemove() {
            MediaAssetEntity entity = new MediaAssetEntity();
            entity.setId(1L);
            entity.setStorageKey("https://cloudinary.com/test.png");
            entity.setType(MediaAssetType.IMAGE);

            when(repo.findById(1L)).thenReturn(Optional.of(entity));
            when(cloudinaryService.extractPublicId("https://cloudinary.com/test.png"))
                    .thenReturn("test");
            when(cloudinaryService.deleteByPublicId("test", "image")).thenReturn("ok");

            service.delete(1L);

            verify(repo).delete(entity);
            verify(cloudinaryService).deleteByPublicId("test", "image");
        }

        @Test
        @DisplayName("[CF] T18: Deletar vídeo usando resource_type correto")
        void deleteById_Video_ShouldUseVideoResourceType() {
            MediaAssetEntity entity = new MediaAssetEntity();
            entity.setId(1L);
            entity.setStorageKey("https://cloudinary.com/video.mp4");
            entity.setType(MediaAssetType.VIDEO);

            when(repo.findById(1L)).thenReturn(Optional.of(entity));
            when(cloudinaryService.extractPublicId("https://cloudinary.com/video.mp4"))
                    .thenReturn("video");
            when(cloudinaryService.deleteByPublicId("video", "video")).thenReturn("ok");

            service.delete(1L);

            verify(cloudinaryService).deleteByPublicId("video", "video");
        }

        @Test
        @DisplayName("[BC] T19: Deletar mídia inexistente não lança erro")
        void deleteById_NotFound_ShouldNotThrow() {
            when(repo.findById(999L)).thenReturn(Optional.empty());

            assertDoesNotThrow(() -> service.delete(999L));
        }

        @Test
        @DisplayName("[CF] T20: Deletar por URL remove do storage")
        void deleteByUrl_Existing_ShouldRemove() {
            String url = "https://cloudinary.com/test.png";
            MediaAssetEntity entity = new MediaAssetEntity();
            entity.setId(1L);
            entity.setStorageKey(url);
            entity.setType(MediaAssetType.IMAGE);

            when(repo.findByStorageKey(url)).thenReturn(Optional.of(entity));
            when(cloudinaryService.extractPublicId(url)).thenReturn("test");
            when(cloudinaryService.deleteByPublicId("test", "image")).thenReturn("ok");

            service.delete(url);

            verify(repo).delete(entity);
            verify(cloudinaryService).deleteByPublicId("test", "image");
        }

        @Test
        @DisplayName("[BC] T21: Deletar URL null não faz nada")
        void deleteByUrl_Null_ShouldNotThrow() {
            assertDoesNotThrow(() -> service.delete((String) null));
            verify(repo, never()).delete(any());
        }

        @Test
        @DisplayName("[BC] T22: Deletar URL externa (não cloudinary) ignora")
        void deleteByUrl_ExternalUrl_ShouldIgnore() {
            String url = "https://external.com/image.png";

            when(repo.findByStorageKey(url)).thenReturn(Optional.empty());

            assertDoesNotThrow(() -> service.delete(url));
            verify(cloudinaryService, never()).deleteByPublicId(anyString(), anyString());
        }
    }

    @Nested
    @DisplayName("Segurança e Validação")
    class SecurityValidation {

        @Test
        @DisplayName("[SI] T23: Upload com MIME type malicioso bloqueado")
        void upload_MaliciousMimeType_ShouldBlock() throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication auth = new UsernamePasswordAuthenticationToken("user", null, java.util.List.of());
            when(securityContext.getAuthentication()).thenReturn(auth);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getSize()).thenReturn(1024L);
            when(file.getContentType()).thenReturn("application/x-sh");
            when(file.getOriginalFilename()).thenReturn("safe.png");

            assertThrows(IllegalArgumentException.class, () -> service.storeImage(file));
        }

        @Test
        @DisplayName("[SI] T24: Upload executável disfarçado bloqueado")
        void upload_DisguisedExecutable_ShouldBlock() throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            Authentication auth = new UsernamePasswordAuthenticationToken("user", null, java.util.List.of());
            when(securityContext.getAuthentication()).thenReturn(auth);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getSize()).thenReturn(1024L);
            when(file.getContentType()).thenReturn("application/x-msdownload");
            when(file.getOriginalFilename()).thenReturn("image.png");

            assertThrows(IllegalArgumentException.class, () -> service.storeImage(file));
        }

        @Test
        @DisplayName("[SI] T25: Arquivo vazio (null) rejeitado")
        void upload_NullFile_ShouldThrow() {
            assertThrows(IllegalArgumentException.class, () -> service.storeImage(null));
        }

        @Test
        @DisplayName("[FE] T26: Falha no Cloudinary propaga MediaStorageException")
        void upload_CloudinaryFailure_ShouldPropagate() throws IOException {
            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(null);
            SecurityContextHolder.setContext(securityContext);

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getSize()).thenReturn(1024L);
            when(file.getContentType()).thenReturn("image/png");
            when(file.getOriginalFilename()).thenReturn("test.png");
            when(file.getBytes()).thenReturn(new byte[100]);

            when(cloudinaryService.upload(any(MultipartFile.class)))
                    .thenThrow(new MediaStorageException("Falha no upload", new RuntimeException()));

            assertThrows(MediaStorageException.class, () -> service.storeImage(file));
        }
    }

    @Nested
    @DisplayName("Upload por Bytes")
    class UploadBytes {

        @Test
        @DisplayName("[CF] T27: Upload por bytes funciona corretamente")
        void uploadBytes_Valid_ShouldPersist() {
            when(cloudinaryService.upload(any(byte[].class)))
                    .thenReturn("https://cloudinary.com/bytes.png");

            MediaAssetEntity savedEntity = new MediaAssetEntity();
            savedEntity.setId(1L);
            savedEntity.setStorageKey("https://cloudinary.com/bytes.png");
            savedEntity.setMimeType("image/png");
            savedEntity.setSizeBytes(100L);

            when(repo.findByStorageKey(anyString())).thenReturn(Optional.empty());
            when(repo.save(any(MediaAssetEntity.class))).thenReturn(savedEntity);

            MediaAsset domainAsset = mock(MediaAsset.class);
            when(mapper.toDomain(any(MediaAssetEntity.class))).thenReturn(domainAsset);

            MediaAsset result = service.upload(
                    new byte[100], "bytes.png", "image/png", true);

            assertNotNull(result);
            verify(repo).save(any(MediaAssetEntity.class));
        }

        @Test
        @DisplayName("[BC] T28: Upload bytes com contentType null persiste null")
        void uploadBytes_NullContentType_ShouldPersistNull() {
            when(cloudinaryService.upload(any(byte[].class)))
                    .thenReturn("https://cloudinary.com/test.bin");

            MediaAssetEntity savedEntity = new MediaAssetEntity();
            savedEntity.setId(1L);
            when(repo.findByStorageKey(anyString())).thenReturn(Optional.empty());
            when(repo.save(any(MediaAssetEntity.class))).thenAnswer(inv -> {
                MediaAssetEntity entity = inv.getArgument(0);
                assertNull(entity.getMimeType());
                return entity;
            });

            MediaAsset domainAsset = mock(MediaAsset.class);
            when(mapper.toDomain(any(MediaAssetEntity.class))).thenReturn(domainAsset);

            service.upload(new byte[100], "test.bin", null, true);

            verify(repo).save(any(MediaAssetEntity.class));
        }
    }
}