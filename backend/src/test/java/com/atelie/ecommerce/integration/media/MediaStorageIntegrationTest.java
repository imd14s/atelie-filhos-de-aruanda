package com.atelie.ecommerce.integration.media;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test to verify that media files are correctly saved to the filesystem
 * and their metadata (especially the 'type' field) is correctly persisted in the database.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
public class MediaStorageIntegrationTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private JpaCategoryRepository categoryRepository;

    @Value("${app.storage.local.path:./uploads}")
    private String uploadPath;

    private CategoryEntity category;

    @BeforeEach
    void setUp() throws Exception {
        // Ensure upload directory exists for testing
        Files.createDirectories(Paths.get(uploadPath));
        
        category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        category.setName("Media Test Category");
        category.setActive(true);
        categoryRepository.save(category);
    }

    @Test
    void testImageAndVideoStorage() {
        // 1. Prepare files
        MockMultipartFile imageFile = new MockMultipartFile(
                "images", "test-image.jpg", "image/jpeg", "fake image content".getBytes());
        MockMultipartFile videoFile = new MockMultipartFile(
                "images", "test-video.mp4", "video/mp4", "fake video content".getBytes());

        // 2. Create product request
        Product domain = Product.builder()
                .name("Media Test Product")
                .categoryId(category.getId())
                .price(BigDecimal.TEN)
                .variants(Collections.singletonList(
                        ProductVariant.builder()
                                .name("Main Variant")
                                .sku("MEDIA-TEST-SKU-" + UUID.randomUUID().toString().substring(0, 8))
                                .isMain(true)
                                .media(Arrays.asList(
                                        ProductMedia.builder().url("cid:test-image.jpg").type("IMAGE").build(),
                                        ProductMedia.builder().url("cid:test-video.mp4").type("VIDEO").build()
                                ))
                                .build()
                ))
                .build();

        // 3. Save product with media
        Product saved = productService.saveProduct(domain, new MockMultipartFile[]{imageFile, videoFile});

        // 4. Assert DB state
        ProductEntity entity = productRepository.findById(saved.getId()).orElseThrow();
        assertFalse(entity.getMedia().isEmpty(), "Product should have media");
        
        // Note: The total media might be shared among variants, but here we check the product's aggregate media
        assertTrue(entity.getMedia().size() >= 2, "Product should have at least 2 media items");

        boolean foundImage = false;
        boolean foundVideo = false;

        for (ProductMediaEntity media : entity.getMedia()) {
            // 5. Assert physical file existence
            String url = media.getUrl();
            String filename = url.substring(url.lastIndexOf("/") + 1);
            Path filePath = Paths.get(uploadPath).resolve(filename);
            File file = filePath.toFile();
            
            assertTrue(file.exists(), "File should exist on disk: " + filePath.toAbsolutePath());

            if ("IMAGE".equals(media.getType())) foundImage = true;
            if ("VIDEO".equals(media.getType())) foundVideo = true;
            
            // Clean up test file
            file.delete();
        }

        assertTrue(foundImage, "Image media type not found in DB record");
        assertTrue(foundVideo, "Video media type not found in DB record");
    }
}
