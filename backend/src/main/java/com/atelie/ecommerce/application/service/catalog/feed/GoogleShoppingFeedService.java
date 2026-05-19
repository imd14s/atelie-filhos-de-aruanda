package com.atelie.ecommerce.application.service.catalog.feed;

/**
 * Service interface for generating Google Shopping product feed XML.
 * Expects: nothing (stateless invocation).
 * Returns: a complete RSS 2.0 XML string compliant with Google Merchant Center spec.
 */
public interface GoogleShoppingFeedService {

    /**
     * Generates a Google Shopping RSS 2.0 XML feed containing all active product variants.
     * Expects: product gateway to return active products.
     * Returns: well-formed XML string with rss, channel, and item elements.
     */
    String generateFeed();
}
