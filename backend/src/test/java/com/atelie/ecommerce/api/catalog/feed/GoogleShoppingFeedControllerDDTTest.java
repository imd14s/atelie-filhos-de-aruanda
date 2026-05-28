package com.atelie.ecommerce.api.catalog.feed;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.service.catalog.feed.GoogleShoppingFeedService;

/**
 * DDT tests for GoogleShoppingFeedController.
 * Covers: [CF] Happy Path, [SA] Security/Access, [BC] Boundary/Headers.
 * Follows data-driven methodology with @SpringBootTest + @AutoConfigureMockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] GoogleShoppingFeedController - Data-Driven Tests")
class GoogleShoppingFeedControllerDDTTest {

    private static final String FEED_URL = "/api/products/feed/google-shopping";
    private static final String SAMPLE_XML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
            + "<rss version=\"2.0\" xmlns:g=\"http://base.google.com/ns/1.0\">"
            + "<channel><title>Test Store</title></channel></rss>";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GoogleShoppingFeedService feedService;

    @BeforeEach
    void setUp() {
        when(feedService.generateFeed()).thenReturn(SAMPLE_XML);
    }

    @Nested
    @DisplayName("[CF] Caminho Feliz")
    class HappyPathBatch {

        /**
         * [CF01] GET feed returns 200 with application/xml content type.
         * Expects: HTTP 200 and Content-Type header contains "application/xml".
         */
        @Test
        @DisplayName("CF01: GET feed returns 200 with application/xml content type")
        void getFeed_Returns200WithXmlContentType() throws Exception {
            mockMvc.perform(get(FEED_URL)
                            .accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_XML));
        }

        /**
         * [CF02] GET feed returns valid XML with rss root element.
         * Expects: response body starts with <?xml and contains <rss>.
         */
        @Test
        @DisplayName("CF02: GET feed returns valid XML with rss element")
        void getFeed_ReturnsValidXmlWithRssElement() throws Exception {
            mockMvc.perform(get(FEED_URL)
                            .accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("<?xml")))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("<rss")));
        }
    }

    @Nested
    @DisplayName("[SA] Segurança / Acesso")
    class SecurityBatch {

        /**
         * [SA01] GET feed without authentication returns 200 (public endpoint).
         * Expects: no 401/403 — the feed is covered by GET /api/products/** permitAll.
         */
        @Test
        @DisplayName("SA01: GET feed without authentication returns 200 (public)")
        void getFeed_WithoutAuth_Returns200() throws Exception {
            mockMvc.perform(get(FEED_URL)
                            .accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("[BC] Boundary / Headers")
    class BoundaryBatch {

        /**
         * [BC01] Response contains Cache-Control header with max-age=3600.
         * Expects: Cache-Control header present with 1-hour directive.
         */
        @Test
        @DisplayName("BC01: Response contains Cache-Control header")
        void getFeed_ContainsCacheControlHeader() throws Exception {
            mockMvc.perform(get(FEED_URL)
                            .accept(MediaType.APPLICATION_XML))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("max-age=3600")));
        }
    }
}
