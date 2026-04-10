package com.atelie.ecommerce.api.catalog.product.image;

import com.atelie.ecommerce.domain.catalog.model.ProductImageResponse;
import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] ProductImageController - Integration Tests")
class ProductImageControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    private UUID productId;

    @BeforeEach
    void setUp() {
        productId = TestConstants.productUuid();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Upload image for product should succeed")
    void uploadImage_ValidFile_ShouldSucceed() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test-image.jpg",
            MediaType.IMAGE_JPEG_VALUE,
            "fake image content".getBytes()
        );

        UUID imageId = UUID.randomUUID();
        ProductImageResponse mockResponse = new ProductImageResponse(imageId, "http://res.cloudinary.com/test.jpg");

        when(productService.uploadImage(argThat(f -> f != null && !f.isEmpty()))).thenReturn(mockResponse);

        mockMvc.perform(multipart("/api/products/{productId}/image", productId)
            .file(file)
            .contentType(MediaType.MULTIPART_FORM_DATA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(imageId.toString()))
            .andExpect(jsonPath("$.url").value("http://res.cloudinary.com/test.jpg"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Upload empty file should fail")
    void uploadImage_EmptyFile_ShouldFail() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "empty.jpg",
            MediaType.IMAGE_JPEG_VALUE,
            new byte[0]
        );

        when(productService.uploadImage(any())).thenThrow(new IllegalArgumentException("Arquivo inválido"));

        mockMvc.perform(multipart("/api/products/{productId}/image", productId)
            .file(file)
            .contentType(MediaType.MULTIPART_FORM_DATA))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot upload product images")
    void uploadImage_CustomerRole_ShouldFail() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test-image.jpg",
            MediaType.IMAGE_JPEG_VALUE,
            "fake image content".getBytes()
        );

        mockMvc.perform(multipart("/api/products/{productId}/image", productId)
            .file(file)
            .contentType(MediaType.MULTIPART_FORM_DATA))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[SA] Unauthenticated user cannot upload product images")
    void uploadImage_Unauthenticated_ShouldFail() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test-image.jpg",
            MediaType.IMAGE_JPEG_VALUE,
            "fake image content".getBytes()
        );

        mockMvc.perform(multipart("/api/products/{productId}/image", productId)
            .file(file)
            .contentType(MediaType.MULTIPART_FORM_DATA))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Upload non-image file should fail")
    void uploadImage_NonImageFile_ShouldFail() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "document.txt",
            MediaType.TEXT_PLAIN_VALUE,
            "not an image".getBytes()
        );

        when(productService.uploadImage(any())).thenThrow(new IllegalArgumentException("Tipo de arquivo não permitido"));

        mockMvc.perform(multipart("/api/products/{productId}/image", productId)
            .file(file)
            .contentType(MediaType.MULTIPART_FORM_DATA))
            .andExpect(status().isUnprocessableEntity());
    }
}