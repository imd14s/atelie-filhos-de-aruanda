package com.atelie.ecommerce.api.catalog.feed;

import java.util.concurrent.TimeUnit;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.catalog.feed.GoogleShoppingFeedService;

/**
 * REST controller that exposes the Google Shopping product feed endpoint.
 * Returns RSS 2.0 XML for Google Merchant Center scheduled fetch.
 * Expects: GoogleShoppingFeedService to generate the feed XML.
 * Returns: ResponseEntity with XML content type and 1-hour cache header.
 */
@RestController
@RequestMapping("/api/products/feed")
public class GoogleShoppingFeedController {

    private static final String CACHE_MAX_AGE_HEADER = "max-age=3600";

    private final GoogleShoppingFeedService feedService;

    /**
     * Constructs the controller with the feed service dependency.
     * @param feedService the service that generates the Google Shopping feed XML
     */
    public GoogleShoppingFeedController(GoogleShoppingFeedService feedService) {
        this.feedService = feedService;
    }

    /**
     * Generates and returns the Google Shopping product feed as XML.
     * Caches the response for 1 hour to avoid regenerating on every Google crawl.
     * Expects: GET request to /api/products/feed/google-shopping.
     * Returns: 200 OK with application/xml body and Cache-Control header.
     */
    @GetMapping(value = "/google-shopping", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> getGoogleShoppingFeed() {
        String xmlFeed = feedService.generateFeed();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
                .body(xmlFeed);
    }
}
