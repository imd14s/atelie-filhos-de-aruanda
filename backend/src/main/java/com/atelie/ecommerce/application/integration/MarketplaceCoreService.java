package com.atelie.ecommerce.application.integration;

import com.atelie.ecommerce.domain.integration.model.MarketplaceIntegration;
import com.atelie.ecommerce.application.mapper.MarketplaceIntegrationMapper;
import com.atelie.ecommerce.infrastructure.persistence.integration.entity.MarketplaceIntegrationEntity;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.security.EncryptionUtility;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MarketplaceCoreService {

    private static final Logger log = LoggerFactory.getLogger(MarketplaceCoreService.class);

    private final MarketplaceIntegrationFactory factory;
    private final JpaMarketplaceIntegrationRepository repository;
    private final EncryptionUtility encryptionUtility;
    private final ObjectMapper objectMapper;
    private final JpaProductRepository productRepository;
    private final JpaCategoryRepository categoryRepository;
    private final JpaServiceProviderRepository providerRepository;

    public MarketplaceCoreService(MarketplaceIntegrationFactory factory,
            JpaMarketplaceIntegrationRepository repository,
            EncryptionUtility encryptionUtility,
            ObjectMapper objectMapper,
            JpaProductRepository productRepository,
            JpaCategoryRepository categoryRepository,
            JpaServiceProviderRepository providerRepository) {
        this.factory = factory;
        this.repository = repository;
        this.encryptionUtility = encryptionUtility;
        this.objectMapper = objectMapper;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.providerRepository = providerRepository;
    }

    @Transactional
    public MarketplaceIntegration createIntegration(String provider, String accountName) {
        MarketplaceIntegrationEntity integration = new MarketplaceIntegrationEntity(provider, false);
        integration.setAccountName(accountName);
        return MarketplaceIntegrationMapper.toDomain(repository.save(integration));
    }

    public List<MarketplaceIntegration> getAllIntegrations() {
        return repository.findAll().stream()
                .map(MarketplaceIntegrationMapper::toDomain)
                .collect(Collectors.toList());
    }

    public Optional<MarketplaceIntegration> getIntegrationById(UUID id) {
        return repository.findById(id).map(MarketplaceIntegrationMapper::toDomain);
    }

    public Optional<MarketplaceIntegration> getIntegrationByProvider(String provider) {
        return repository.findAllByProvider(provider).stream()
                .findFirst()
                .map(MarketplaceIntegrationMapper::toDomain);
    }

    @Transactional
    public MarketplaceIntegration saveCredentialsByProvider(String provider, Map<String, String> credentials) {
        try {
            MarketplaceIntegrationEntity integration = repository.findAllByProvider(provider).stream()
                    .findFirst()
                    .orElseGet(() -> {
                        MarketplaceIntegrationEntity ni = new MarketplaceIntegrationEntity(provider, false);
                        ni.setAccountName(provider);
                        return ni;
                    });

            String jsonCredentials = objectMapper.writeValueAsString(credentials);
            integration.setEncryptedCredentials(encryptionUtility.encrypt(jsonCredentials));

            return MarketplaceIntegrationMapper.toDomain(repository.save(integration));
        } catch (Exception e) {
            log.error("Error saving credentials for provider {}", provider, e);
            throw new RuntimeException("Failed to save credentials", e);
        }
    }

    public void testConnection(String provider, Map<String, String> credentials) {
        IMarketplaceAdapter adapter = factory.getAdapter(provider)
                .orElseThrow(() -> new NotFoundException("Adapter not found for " + provider));
        adapter.testConnection(credentials);
    }

    public String getAuthorizationUrlByProvider(String provider, String redirectUri) {
        MarketplaceIntegrationEntity integration = repository.findAllByProvider(provider).stream()
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Integration not found for " + provider));

        IMarketplaceAdapter adapter = factory.getAdapter(integration.getProvider())
                .orElseThrow(() -> new NotFoundException("Adapter not found for " + integration.getProvider()));

        Map<String, String> credentials = integration.getEncryptedCredentials() != null
                ? getDecryptedCredentials(integration)
                : Map.of();

        return adapter.getAuthUrl(credentials, redirectUri, integration.getId().toString());
    }

    @Transactional
    public void handleCallback(String provider, String code, String redirectUri, String state) {
        if (state == null || state.isBlank()) {
            throw new RuntimeException("Invalid state in callback");
        }
        UUID integrationId = UUID.fromString(state);
        MarketplaceIntegrationEntity integration = repository.findById(integrationId)
                .orElseThrow(() -> new RuntimeException("Integration not found for ID " + integrationId));

        IMarketplaceAdapter adapter = factory.getAdapter(integration.getProvider())
                .orElseThrow(() -> new RuntimeException("Adapter not found for " + integration.getProvider()));

        Map<String, String> credentials = integration.getEncryptedCredentials() != null
                ? getDecryptedCredentials(integration)
                : Map.of();
        Map<String, Object> authPayload = adapter.handleAuthCallback(code, credentials, redirectUri);

        try {
            integration.setAuthPayload(objectMapper.writeValueAsString(authPayload));
            integration.setActive(true);
            if (authPayload.containsKey("user_id")) integration.setExternalSellerId(String.valueOf(authPayload.get("user_id")));
            repository.save(integration);
        } catch (Exception e) {
            log.error("Error saving auth payload", e);
            throw new RuntimeException("Failed to save auth payload", e);
        }
    }

    public void ensureValidToken(UUID integrationId) {
        MarketplaceIntegrationEntity integration = repository.findById(integrationId).orElse(null);
        if (integration == null || !integration.isActive() || integration.getAuthPayload() == null) return;

        try {
            Map<String, Object> payload = objectMapper.readValue(integration.getAuthPayload(), Map.class);
            Object expiresAtObj = payload.get("expiresAt");
            if (expiresAtObj instanceof Long expiresAt && System.currentTimeMillis() >= (expiresAt - 600000)) {
                IMarketplaceAdapter adapter = factory.getAdapter(integration.getProvider()).orElse(null);
                if (adapter != null) {
                    Map<String, Object> newPayload = adapter.refreshToken(integration, getDecryptedCredentials(integration));
                    if (!newPayload.isEmpty()) {
                        integration.setAuthPayload(objectMapper.writeValueAsString(newPayload));
                        repository.save(integration);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error refreshing token", e);
        }
    }

    private Map<String, String> getDecryptedCredentials(MarketplaceIntegrationEntity integration) {
        try {
            String decrypted = encryptionUtility.decrypt(integration.getEncryptedCredentials());
            return objectMapper.readValue(decrypted, Map.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to decrypt credentials", e);
        }
    }

    public void handleWebhook(String provider, Map<String, Object> payload) {
        IMarketplaceAdapter adapter = factory.getAdapter(provider)
                .orElseThrow(() -> new RuntimeException("Adapter not found for " + provider));

        List<MarketplaceIntegrationEntity> integrations = repository.findByProviderAndActiveTrue(provider);

        String incomingSellerId = null;
        if (payload.containsKey("user_id")) incomingSellerId = String.valueOf(payload.get("user_id"));
        if (payload.containsKey("seller_id")) incomingSellerId = String.valueOf(payload.get("seller_id"));

        if (incomingSellerId != null) {
            MarketplaceIntegrationEntity specificIntegration = repository
                    .findByProviderAndExternalSellerId(provider, incomingSellerId).orElse(null);
            if (specificIntegration != null && specificIntegration.isActive()) {
                adapter.handleWebhook(specificIntegration, payload);
                return;
            }
        }

        for (MarketplaceIntegrationEntity integration : integrations) {
            adapter.handleWebhook(integration, payload);
        }
    }

    @Transactional
    public int syncProductsByProvider(String provider) {
        MarketplaceIntegrationEntity integration = repository.findAllByProvider(provider).stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Integration not configured for " + provider));
        
        IMarketplaceAdapter adapter = factory.getAdapter(integration.getProvider())
                .orElseThrow(() -> new RuntimeException("Adapter not found for " + integration.getProvider()));

        List<ProductEntity> remoteProducts = adapter.fetchProducts(integration);
        ServiceProviderEntity ecommerceProvider = providerRepository.findByCode("LOJA_VIRTUAL").orElse(null);
        CategoryEntity defaultCategory = categoryRepository.findAll().stream().filter(CategoryEntity::getActive).findFirst().orElse(null);

        int count = 0;
        for (ProductEntity remote : remoteProducts) {
            if (productRepository.findByNameContainingIgnoreCase(remote.getName(), org.springframework.data.domain.PageRequest.of(0, 1)).isEmpty()) {
                remote.setCategory(defaultCategory);
                remote.setActive(true);
                if (ecommerceProvider != null) remote.setMarketplaces(Set.of(ecommerceProvider));
                productRepository.save(remote);
                count++;
            }
        }
        return count;
    }

    public void exportProductById(UUID integrationId, UUID productId) {
        ensureValidToken(integrationId);
        MarketplaceIntegrationEntity integration = repository.findById(integrationId)
                .orElseThrow(() -> new RuntimeException("Integration not found: " + integrationId));
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));

        IMarketplaceAdapter adapter = factory.getAdapter(integration.getProvider())
                .orElseThrow(() -> new RuntimeException("Adapter not found"));
        adapter.exportProduct(product, integration);
    }
}
