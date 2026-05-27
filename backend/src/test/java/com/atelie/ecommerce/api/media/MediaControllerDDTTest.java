package com.atelie.ecommerce.api.media;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.dto.media.MediaResponse;
import com.atelie.ecommerce.application.service.media.MediaApplicationService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.model.MediaAsset;

/**
 * DDT Test for MediaController - Security and Boundary focused.
 * 
 * [CF] Caminho Feliz: Normal upload and download scenarios
 * [BC] Boundary: Edge cases with file sizes and formats
 * [FE] Falha Dominio: Invalid file scenarios
 * [SA] Security Access: Authorization tests
 * [SI] Security Injection: Path traversal and XSS attempts
 * [SD] Security Data: Data exposure prevention
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] MediaController - Data Driven Tests")
class MediaControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MediaApplicationService mediaService;

    @Test
    @WithMockUser
    @DisplayName("[CF] Upload valid JPEG image should succeed")
    void upload_JpegImage_ShouldSucceed() throws Exception {
        byte[] content = "valid-image-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "image.jpg", "image/jpeg", content);

        MediaAsset mockAsset = mock(MediaAsset.class);
        when(mockAsset.getId()).thenReturn(1L);
        when(mockAsset.getStorageKey()).thenReturn("media/image.jpg");
        when(mockAsset.getType()).thenReturn("image/jpeg");
        when(mockAsset.getOriginalFilename()).thenReturn("image.jpg");

        when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(mockAsset);

        mockMvc.perform(multipart("/api/media").file(file).param("category", "images").param("public", "false"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser
    @DisplayName("[CF] Upload valid PNG image should succeed")
    void upload_PngImage_ShouldSucceed() throws Exception {
        byte[] content = "valid-png-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", content);

        MediaAsset mockAsset = mock(MediaAsset.class);
        when(mockAsset.getId()).thenReturn(1L);
        when(mockAsset.getStorageKey()).thenReturn("media/image.png");
        when(mockAsset.getType()).thenReturn("image/png");
        when(mockAsset.getOriginalFilename()).thenReturn("image.png");

        when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(mockAsset);

        mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isCreated());
    }

    @Test
    @WithMockUser
    @DisplayName("[CF] Download public media should redirect to CDN")
    void downloadPublic_MediaExists_ShouldRedirect() throws Exception {
        when(mediaService.getUrl(1L)).thenReturn(Optional.of("https://cdn.example.com/media/1.jpg"));

        mockMvc.perform(get("/api/media/public/1.jpg")).andExpect(status().isFound())
                .andExpect(redirectedUrl("https://cdn.example.com/media/1.jpg"));
    }

    @Test
    @WithMockUser
    @DisplayName("[BC] Upload with null category should use default")
    void upload_NullCategory_ShouldUseDefault() throws Exception {
        byte[] content = "image-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", content);

        MediaAsset mockAsset = mock(MediaAsset.class);
        when(mockAsset.getId()).thenReturn(1L);
        when(mockAsset.getStorageKey()).thenReturn("media/test.jpg");
        when(mockAsset.getType()).thenReturn("image/jpeg");
        when(mockAsset.getOriginalFilename()).thenReturn("test.jpg");

        when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(mockAsset);

        mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isCreated());
    }

    @Test
    @WithMockUser
    @DisplayName("[BC] Upload with empty filename should handle correctly")
    void upload_EmptyFilename_ShouldHandle() throws Exception {
        byte[] content = "image-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "", "image/jpeg", content);

        MediaAsset mockAsset = mock(MediaAsset.class);
        when(mockAsset.getId()).thenReturn(1L);
        when(mockAsset.getStorageKey()).thenReturn("media/1");
        when(mockAsset.getType()).thenReturn("image/jpeg");
        when(mockAsset.getOriginalFilename()).thenReturn("");

        when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(mockAsset);

        mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isCreated());
    }

    @Test
    @WithMockUser
    @DisplayName("[FE] Upload invalid file type should fail")
    void upload_InvalidFileType_ShouldFail() throws Exception {
        byte[] content = "invalid-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "bad.exe", "application/octet-stream", content);

        when(mediaService.upload(any(), any(), anyBoolean()))
                .thenThrow(new IllegalArgumentException("Tipo nao permitido"));

        mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser
    @DisplayName("[FE] Download non-existent media should return 404")
    void downloadPublic_MediaNotFound_ShouldReturn404() throws Exception {
        when(mediaService.getUrl(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/media/public/999.jpg")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    @DisplayName("[FE] Download with invalid ID format should return 404")
    void downloadPublic_InvalidIdFormat_ShouldReturn404() throws Exception {
        mockMvc.perform(get("/api/media/public/invalid.jpg")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[SA] Upload without authentication should fail")
    void upload_Unauthenticated_ShouldFail() throws Exception {
        byte[] content = "image-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", content);

        mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("[SA] Upload with valid auth should succeed")
    void upload_AuthenticatedUser_ShouldSucceed() throws Exception {
        byte[] content = "image-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", content);

        MediaAsset mockAsset = mock(MediaAsset.class);
        when(mockAsset.getId()).thenReturn(1L);
        when(mockAsset.getStorageKey()).thenReturn("media/test.jpg");
        when(mockAsset.getType()).thenReturn("image/jpeg");
        when(mockAsset.getOriginalFilename()).thenReturn("test.jpg");

        when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(mockAsset);

        mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isCreated());
    }

@Test
@DisplayName("[SA] Download public media without auth returns not found (endpoint is public)")
void downloadPublic_Unauthenticated_ShouldFail() throws Exception {
    mockMvc.perform(get("/api/media/public/1.jpg")).andExpect(status().isNotFound());
}

	@Test
	@WithMockUser
	@DisplayName("[SI] Path traversal in filename should be rejected")
	void upload_PathTraversalInFilename_ShouldBeRejected() throws Exception {
		byte[] content = "malicious-data".getBytes();
		MockMultipartFile file = new MockMultipartFile("file", "../../../etc/passwd", "text/plain", content);

		when(mediaService.upload(any(), any(), anyBoolean()))
			.thenThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException(
				"filename contém caracteres inválidos (Path Traversal detectado)"));

		mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser
	@DisplayName("[SI] XSS attempt in filename should be rejected")
	void upload_XSSInFilename_ShouldBeRejected() throws Exception {
		byte[] content = "image-data".getBytes();
		String maliciousFilename = "<script>alert('xss')</script>.jpg";
		MockMultipartFile file = new MockMultipartFile("file", maliciousFilename, "image/jpeg", content);

		when(mediaService.upload(any(), any(), anyBoolean()))
			.thenThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException(
				"filename contém caracteres inválidos (XSS detectado)"));

		mockMvc.perform(multipart("/api/media").file(file))
			.andExpect(status().isUnprocessableEntity());
	}

    @Test
    @WithMockUser
    @DisplayName("[SI] Path traversal in download URL should be rejected")
    void downloadPublic_PathTraversal_ShouldBeRejected() throws Exception {
        String maliciousPath = "..%2F..%2F..%2Fetc%2Fpasswd";
        mockMvc.perform(get("/api/media/public/" + maliciousPath)).andExpect(status().is4xxClientError());
    }

	@Test
	@WithMockUser
	@DisplayName("[SI] Null byte injection in filename should be rejected")
	void upload_NullByteInFilename_ShouldBeRejected() throws Exception {
		byte[] content = "image-data".getBytes();
		String maliciousFilename = "image%00.jpg";
		MockMultipartFile file = new MockMultipartFile("file", maliciousFilename, "image/jpeg", content);

		when(mediaService.upload(any(), any(), anyBoolean()))
			.thenThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException(
				"filename contém caracteres inválidos"));

		mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isUnprocessableEntity());
	}

    @Test
    @WithMockUser
    @DisplayName("[SD] Upload response should not expose internal paths")
    void upload_ShouldNotExposeInternalPaths() throws Exception {
        byte[] content = "image-data".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", content);

        MediaAsset mockAsset = mock(MediaAsset.class);
        when(mockAsset.getId()).thenReturn(1L);
        when(mockAsset.getStorageKey()).thenReturn("media/test.jpg");
        when(mockAsset.getType()).thenReturn("image/jpeg");
        when(mockAsset.getOriginalFilename()).thenReturn("test.jpg");

        when(mediaService.upload(any(), any(), anyBoolean())).thenReturn(mockAsset);

mockMvc.perform(multipart("/api/media").file(file)).andExpect(status().isCreated())
        .andExpect(jsonPath("$.url").exists())
        .andExpect(jsonPath("$.url").value("media/test.jpg"))
        .andExpect(jsonPath("$.internalPath").doesNotExist())
        .andExpect(jsonPath("$.serverPath").doesNotExist())
        .andExpect(jsonPath("$.absolutePath").doesNotExist());
  }

  // ==================== DELETE TESTS ====================

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("[CF] DELETE existing media as ADMIN returns 204")
  void delete_ExistingMedia_AsAdmin_Returns204() throws Exception {
    mockMvc.perform(delete("/api/media/1"))
        .andExpect(status().isNoContent());
  }

  @Test
  @DisplayName("[SA] DELETE without auth returns 401")
  void delete_Unauthenticated_Returns401() throws Exception {
    mockMvc.perform(delete("/api/media/1"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "CUSTOMER")
  @DisplayName("[SA] DELETE as CUSTOMER returns 403")
  void delete_AsCustomer_Returns403() throws Exception {
    mockMvc.perform(delete("/api/media/1"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("[FE] DELETE non-existent media returns 404")
  void delete_NonExistentMedia_Returns404() throws Exception {
    doThrow(new NotFoundException("Media not found with id: 999"))
        .when(mediaService).delete(999L);

    mockMvc.perform(delete("/api/media/999"))
        .andExpect(status().isNotFound());
  }

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF] PATCH set cover as ADMIN should return 200")
	void setAsCover_AsAdmin_ShouldReturn200() throws Exception {
		MediaResponse response = new MediaResponse("1", "media/product-img.jpg", "IMAGE", "product-img.jpg");
		when(mediaService.setAsCover(1L)).thenReturn(response);

		mockMvc.perform(patch("/api/media/1/cover").with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value("1"))
			.andExpect(jsonPath("$.url").value("media/product-img.jpg"))
			.andExpect(jsonPath("$.type").value("IMAGE"));
	}

	@Test
	@DisplayName("[SA] PATCH set cover without auth should return 401")
	void setAsCover_Unauthenticated_ShouldReturn401() throws Exception {
		mockMvc.perform(patch("/api/media/1/cover"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[SA] PATCH set cover as CUSTOMER should return 403")
	void setAsCover_AsCustomer_ShouldReturn403() throws Exception {
		mockMvc.perform(patch("/api/media/1/cover").with(csrf()))
			.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE] PATCH non-existent media should return 404")
	void setAsCover_NotFound_ShouldReturn404() throws Exception {
		when(mediaService.setAsCover(999L)).thenThrow(new NotFoundException("Media not found with id: 999"));

		mockMvc.perform(patch("/api/media/999/cover").with(csrf()))
			.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE] PATCH video as cover should return 422")
	void setAsCover_Video_ShouldReturn422() throws Exception {
		when(mediaService.setAsCover(2L)).thenThrow(new BusinessException("Videos cannot be set as cover image"));

		mockMvc.perform(patch("/api/media/2/cover").with(csrf()))
			.andExpect(status().isUnprocessableEntity());
	}
}
