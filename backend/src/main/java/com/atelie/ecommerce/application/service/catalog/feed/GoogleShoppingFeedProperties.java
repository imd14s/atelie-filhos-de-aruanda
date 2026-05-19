package com.atelie.ecommerce.application.service.catalog.feed;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for Google Shopping feed generation.
 * Reads from 'app.google-shopping.feed' prefix in application.yml.
 * Expects: base-url, brand, store-name, store-description, default-category-id to be set via YAML.
 * Returns: resolved property values for feed XML generation.
 */
@Component
@ConfigurationProperties(prefix = "app.google-shopping.feed")
public class GoogleShoppingFeedProperties {

    private String baseUrl;
    private String brand;
    private String storeName;
    private String storeDescription;
    private String defaultCategoryId;

    /**
     * Gets the base URL of the store for constructing product links.
     * @return the store base URL (e.g., "https://mundodearuanda.com.br")
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * Sets the base URL of the store.
     * @param baseUrl the store base URL
     */
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * Gets the brand name for Google Shopping items.
     * @return the brand name (e.g., "Ateliê Filhos de Aruanda")
     */
    public String getBrand() {
        return brand;
    }

    /**
     * Sets the brand name for Google Shopping items.
     * @param brand the brand name
     */
    public void setBrand(String brand) {
        this.brand = brand;
    }

    /**
     * Gets the store name used in the RSS channel title.
     * @return the store name
     */
    public String getStoreName() {
        return storeName;
    }

    /**
     * Sets the store name for the RSS channel title.
     * @param storeName the store name
     */
    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }

    /**
     * Gets the store description for the RSS channel description.
     * @return the store description
     */
    public String getStoreDescription() {
        return storeDescription;
    }

    /**
     * Sets the store description for the RSS channel.
     * @param storeDescription the store description
     */
    public void setStoreDescription(String storeDescription) {
        this.storeDescription = storeDescription;
    }

    /**
     * Gets the default Google product category ID.
     * @return the default category ID (e.g., "5144" for Religião e Espiritualidade)
     */
    public String getDefaultCategoryId() {
        return defaultCategoryId;
    }

    /**
     * Sets the default Google product category ID.
     * @param defaultCategoryId the default category ID
     */
    public void setDefaultCategoryId(String defaultCategoryId) {
        this.defaultCategoryId = defaultCategoryId;
    }
}
