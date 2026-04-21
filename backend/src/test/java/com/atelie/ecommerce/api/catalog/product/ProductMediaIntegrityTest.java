package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductUpdateRequest;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class ProductMediaIntegrityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private JpaCategoryRepository categoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private CategoryEntity category;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        category.setName("Media Test Category");
        category.setActive(true);
        categoryRepository.save(category);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_ChangeCover_ShouldSucceedWithoutConflict() throws Exception {
        // 1. Criar produto com imagem A como capa
        var createReq = new ProductCreateRequest();
        createReq.setName("Test Product");
        createReq.setPrice(BigDecimal.TEN);
        createReq.setWeight(BigDecimal.ONE);
        createReq.setHeight(BigDecimal.ONE);
        createReq.setWidth(BigDecimal.ONE);
        createReq.setLength(BigDecimal.ONE);
        createReq.setCategoryId(category.getId());
        createReq.setActive(true);
        var variant = new ProductCreateRequest.VariantRequest();
        variant.setName("Test Product - Main");
        variant.setSku("SKU-123");
        variant.setPrice(BigDecimal.TEN);
        variant.setStock(10);
        variant.setIsMain(true);
        variant.setWeight(BigDecimal.ONE);
        variant.setHeight(BigDecimal.ONE);
        variant.setWidth(BigDecimal.ONE);
        variant.setLength(BigDecimal.ONE);
        
        var media1 = new ProductCreateRequest.MediaItem();
        media1.setUrl("http://imageA.jpg");
        media1.setType("IMAGE");
        media1.setIsMain(true);
        
        variant.setMedia(List.of(media1));
        variant.setImageUrl("http://imageA.jpg");
        createReq.setVariants(List.of(variant));

        String response = mockMvc.perform(multipart("/api/products")
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(createReq).getBytes()))
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        UUID productId = UUID.fromString(objectMapper.readTree(response).get("id").asText());
        UUID variantId = UUID.fromString(objectMapper.readTree(response).get("variants").get(0).get("id").asText());

        // 2. Atualizar produto trocando capa para imagem B
        var updateReq = new ProductUpdateRequest();
        updateReq.setName("Test Product Updated");
        updateReq.setPrice(BigDecimal.TEN);
        updateReq.setWeight(BigDecimal.ONE);
        updateReq.setHeight(BigDecimal.ONE);
        updateReq.setWidth(BigDecimal.ONE);
        updateReq.setLength(BigDecimal.ONE);
        updateReq.setCategoryId(category.getId());
        updateReq.setActive(true);

        var vUpdate = new ProductUpdateRequest.VariantRequest();
        vUpdate.setId(variantId);
        vUpdate.setSku("SKU-123");
        vUpdate.setName("Test Product Updated");
        vUpdate.setPrice(BigDecimal.TEN);
        vUpdate.setStock(10);
        vUpdate.setIsMain(true);
        vUpdate.setWeight(BigDecimal.ONE);
        vUpdate.setHeight(BigDecimal.ONE);
        vUpdate.setWidth(BigDecimal.ONE);
        vUpdate.setLength(BigDecimal.ONE);

        var mediaA = new ProductUpdateRequest.MediaItem();
        mediaA.setUrl("http://imageA.jpg");
        mediaA.setType("IMAGE");
        mediaA.setIsMain(false); // Não é mais capa

        var mediaB = new ProductUpdateRequest.MediaItem();
        mediaB.setUrl("http://imageB.jpg");
        mediaB.setType("IMAGE");
        mediaB.setIsMain(true); // Nova capa

        vUpdate.setMedia(List.of(mediaA, mediaB));
        vUpdate.setImageUrl("http://imageB.jpg");
        updateReq.setVariants(List.of(vUpdate));

        mockMvc.perform(multipart("/api/products/" + productId)
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(updateReq).getBytes()))
                .with(req -> { req.setMethod("PUT"); return req; })
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("http://imageB.jpg"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_WithMultipleImagesAndNoCover_ShouldAutoAssignFirstImageAsCover() throws Exception {
        // Setup initial product
        var createReq = new ProductCreateRequest();
        createReq.setName("Auto Cover Test");
        createReq.setPrice(BigDecimal.TEN);
        createReq.setWeight(BigDecimal.ONE);
        createReq.setHeight(BigDecimal.ONE);
        createReq.setWidth(BigDecimal.ONE);
        createReq.setLength(BigDecimal.ONE);
        createReq.setCategoryId(category.getId());
        createReq.setActive(true);
        var v = new ProductCreateRequest.VariantRequest();
        v.setName("Auto Cover Test - Main");
        v.setSku("SKU-AUTO-" + UUID.randomUUID().toString().substring(0, 8));
        v.setPrice(BigDecimal.TEN);
        v.setStock(10);
        v.setWeight(BigDecimal.ONE);
        v.setHeight(BigDecimal.ONE);
        v.setWidth(BigDecimal.ONE);
        v.setLength(BigDecimal.ONE);
        createReq.setVariants(List.of(v));

        String resp = mockMvc.perform(multipart("/api/products")
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(createReq).getBytes()))
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        
        UUID productId = UUID.fromString(objectMapper.readTree(resp).get("id").asText());

        // Update with 2 images, none marked as cover
        var updateReq = new ProductUpdateRequest();
        updateReq.setName("Auto Cover Test");
        updateReq.setPrice(BigDecimal.TEN);
        updateReq.setWeight(BigDecimal.ONE);
        updateReq.setHeight(BigDecimal.ONE);
        updateReq.setWidth(BigDecimal.ONE);
        updateReq.setLength(BigDecimal.ONE);
        updateReq.setCategoryId(category.getId());
        updateReq.setActive(true);
        var vUpdate = new ProductUpdateRequest.VariantRequest();
        vUpdate.setId(UUID.fromString(objectMapper.readTree(resp).get("variants").get(0).get("id").asText()));
        vUpdate.setSku("SKU-AUTO");
        vUpdate.setName("Auto Cover Test");
        vUpdate.setPrice(BigDecimal.TEN);
        vUpdate.setStock(10);
        vUpdate.setWeight(BigDecimal.ONE);
        vUpdate.setHeight(BigDecimal.ONE);
        vUpdate.setWidth(BigDecimal.ONE);
        vUpdate.setLength(BigDecimal.ONE);

        var img1 = new ProductUpdateRequest.MediaItem();
        img1.setUrl("http://img1.jpg");
        img1.setType("IMAGE");
        img1.setIsMain(false);

        var img2 = new ProductUpdateRequest.MediaItem();
        img2.setUrl("http://img2.jpg");
        img2.setType("IMAGE");
        img2.setIsMain(false);

        vUpdate.setMedia(List.of(img1, img2));
        updateReq.setVariants(List.of(vUpdate));

        mockMvc.perform(multipart("/api/products/" + productId)
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(updateReq).getBytes()))
                .with(req -> { req.setMethod("PUT"); return req; })
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("http://img1.jpg"))
                .andExpect(jsonPath("$.variants[0].media[?(@.main==true)].url").value("http://img1.jpg")); 
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_WithVideoAsFirstMedia_ShouldAssignFirstIMAGEAsCover() throws Exception {
        // Setup initial product
        var createReq = new ProductCreateRequest();
        createReq.setName("Video Cover Test");
        createReq.setPrice(BigDecimal.TEN);
        createReq.setWeight(BigDecimal.ONE);
        createReq.setHeight(BigDecimal.ONE);
        createReq.setWidth(BigDecimal.ONE);
        createReq.setLength(BigDecimal.ONE);
        createReq.setCategoryId(category.getId());
        createReq.setActive(true);
        String dynamicSku = "SKU-VIDEO-" + UUID.randomUUID().toString().substring(0, 8);
        var v = new ProductCreateRequest.VariantRequest();
        v.setName("Video Cover Test");
        v.setSku(dynamicSku);
        v.setPrice(BigDecimal.TEN);
        v.setStock(10);
        v.setWeight(BigDecimal.ONE);
        v.setHeight(BigDecimal.ONE);
        v.setWidth(BigDecimal.ONE);
        v.setLength(BigDecimal.ONE);
        createReq.setVariants(List.of(v));

        String resp = mockMvc.perform(multipart("/api/products")
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(createReq).getBytes()))
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        
        UUID productId = UUID.fromString(objectMapper.readTree(resp).get("id").asText());

        // Update with Video first, then Image
        var updateReq = new ProductUpdateRequest();
        updateReq.setName("Video Cover Test");
        updateReq.setPrice(BigDecimal.TEN);
        updateReq.setWeight(BigDecimal.ONE);
        updateReq.setHeight(BigDecimal.ONE);
        updateReq.setWidth(BigDecimal.ONE);
        updateReq.setLength(BigDecimal.ONE);
        updateReq.setCategoryId(category.getId());
        updateReq.setActive(true);
        var vUpdate = new ProductUpdateRequest.VariantRequest();
        vUpdate.setId(UUID.fromString(objectMapper.readTree(resp).get("variants").get(0).get("id").asText()));
        vUpdate.setSku(dynamicSku);
        vUpdate.setName("Video Cover Test");
        vUpdate.setPrice(BigDecimal.TEN);
        vUpdate.setStock(10);
        vUpdate.setWeight(BigDecimal.ONE);
        vUpdate.setHeight(BigDecimal.ONE);
        vUpdate.setWidth(BigDecimal.ONE);
        vUpdate.setLength(BigDecimal.ONE);

        var video = new ProductUpdateRequest.MediaItem();
        video.setUrl("http://video.mp4");
        video.setType("VIDEO");
        video.setIsMain(true); // Tentando colocar vídeo como capa (não deve permitir)

        var image = new ProductUpdateRequest.MediaItem();
        image.setUrl("http://real-image.jpg");
        image.setType("IMAGE");
        image.setIsMain(false);

        vUpdate.setMedia(List.of(video, image));
        updateReq.setVariants(List.of(vUpdate));

        mockMvc.perform(multipart("/api/products/" + productId)
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(updateReq).getBytes()))
                .with(req -> { req.setMethod("PUT"); return req; })
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("http://real-image.jpg"))
                .andExpect(jsonPath("$.variants[0].media[?(@.url=='http://real-image.jpg')].main").value(true))
                .andExpect(jsonPath("$.variants[0].media[?(@.url=='http://video.mp4')].main").value(false));
    }
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void patchProduct_UpdateMediaAndMainVariant_ShouldSucceed() throws Exception {
        // 1. Criar produto inicial com 1 variante
        var createReq = new ProductCreateRequest();
        createReq.setName("Patch Test Product");
        createReq.setPrice(BigDecimal.TEN);
        createReq.setWeight(BigDecimal.ONE);
        createReq.setHeight(BigDecimal.ONE);
        createReq.setWidth(BigDecimal.ONE);
        createReq.setLength(BigDecimal.ONE);
        createReq.setCategoryId(category.getId());
        createReq.setActive(true);
        var v = new ProductCreateRequest.VariantRequest();
        v.setName("Patch Test - Main");
        v.setSku("SKU-PATCH-1");
        v.setPrice(BigDecimal.TEN);
        v.setStock(10);
        v.setIsMain(true);
        v.setWeight(BigDecimal.ONE);
        v.setHeight(BigDecimal.ONE);
        v.setWidth(BigDecimal.ONE);
        v.setLength(BigDecimal.ONE);
        createReq.setVariants(List.of(v));

        String resp = mockMvc.perform(multipart("/api/products")
                .file(new org.springframework.mock.web.MockMultipartFile("product", "", "application/json", objectMapper.writeValueAsString(createReq).getBytes()))
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        
        UUID productId = UUID.fromString(objectMapper.readTree(resp).get("id").asText());
        UUID variantId = UUID.fromString(objectMapper.readTree(resp).get("variants").get(0).get("id").asText());

        // 2. Patch para adicionar mídia e trocar título via JSON
        java.util.Map<String, Object> patchReq = new java.util.HashMap<>();
        patchReq.put("name", "Patch Test Product Updated");
        
        java.util.Map<String, Object> vPatch = new java.util.HashMap<>();
        vPatch.put("id", variantId.toString());
        vPatch.put("title", "Patch Test Variant Updated");
        
        java.util.Map<String, Object> media = new java.util.HashMap<>();
        media.put("url", "http://patch-image.jpg");
        media.put("type", "IMAGE");
        media.put("isMain", true);
        
        vPatch.put("media", List.of(media));
        vPatch.put("imageUrl", "http://patch-image.jpg");
        
        patchReq.put("variants", List.of(vPatch));

        mockMvc.perform(patch("/api/products/" + productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Patch Test Product Updated"))
                .andExpect(jsonPath("$.imageUrl").value("http://patch-image.jpg"))
                .andExpect(jsonPath("$.variants[0].title").value("Patch Test Variant Updated"));
        
        // 3. Verificar no banco se a mídia foi persistida
        var product = productRepository.findById(productId).orElseThrow();
        var variantEntity = product.getVariants().get(0);
        assert !variantEntity.getMedia().isEmpty() : "Media list should not be empty after patch";
        assert variantEntity.getMedia().iterator().next().getUrl().equals("http://patch-image.jpg");
    }
}
