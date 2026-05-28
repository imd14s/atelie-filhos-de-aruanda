package com.atelie.ecommerce.api.blog;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Integration test for BlogController.
 * Note: This is a basic smoke test. For comprehensive DDT tests, see:
 * - BlogControllerDDTTest.java
 * - AdminBlogControllerDDTTest.java
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("BlogController Integration Tests")
class BlogControllerIntegrationTest {

    @Autowired
    private BlogController blogController;

    @Test
    @DisplayName("Should load BlogController")
    void shouldLoadBlogController() {
        assertNotNull(blogController, "BlogController should be loaded");
    }
}
