package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;
import java.util.LinkedHashSet;

@Entity
@Getter
@Setter
@Table(name = "products", indexes = {
    @Index(name = "idx_products_active", columnList = "active"),
    @Index(name = "idx_products_category", columnList = "category_id")
})
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
public class ProductEntity {
    public ProductEntity() {
        this.images = new LinkedHashSet<>();
        this.marketplaces = new java.util.HashSet<>();
    }

    public ProductEntity(UUID id, String name, String description, BigDecimal price,
            CategoryEntity category, Boolean active) {
        this();
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.active = active;
    }

    @Id
    private UUID id;

    @JsonProperty("title")
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal price;

    @Column(name = "original_price")
    private BigDecimal originalPrice;

    @Column(name = "last_notified_price")
    private BigDecimal lastNotifiedPrice;

    @Transient
    @JsonProperty("stock")
    private Integer stockQuantity;

    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "parent_variant_id")
    private UUID parentVariantId;

    @Transient
    @JsonProperty("discountPercentage")
    private Integer discountPercentage;

    public Integer getDiscountPercentage() {
        if (price != null && originalPrice != null && originalPrice.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = originalPrice.subtract(price);
            return discount.multiply(new BigDecimal("100"))
                    .divide(originalPrice, 0, java.math.RoundingMode.HALF_UP)
                    .intValue();
        }
        return null;
    }

    @Transient
    @JsonProperty("category")
    private UUID categoryId;

    // Suporte a lista de imagens
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "image_url")
    @org.hibernate.annotations.BatchSize(size = 50)
    private Set<String> images = new LinkedHashSet<>();

    @OneToMany(mappedBy = "product", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @org.hibernate.annotations.BatchSize(size = 50)
    private Set<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> variants = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "product_marketplaces", joinColumns = @JoinColumn(name = "product_id"), inverseJoinColumns = @JoinColumn(name = "provider_id"))
    @org.hibernate.annotations.BatchSize(size = 50)
    private java.util.Set<com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity> marketplaces;

    // Campo transiente para facilitar updates via JSON sem DTO específico
    @Transient
    @JsonProperty("marketplaceIds")
    private List<UUID> marketplaceIds;

    public List<UUID> getMarketplaceIds() {
        return marketplaceIds;
    }

    public void setMarketplaceIds(List<UUID> marketplaceIds) {
        this.marketplaceIds = marketplaceIds;
    }

    // Helper para preencher marketplaceIds ao ler do banco (opcional, para
    // serialização)
    @PostLoad
    public void fillMarketplaceIds() {
        if (marketplaces != null) {
            this.marketplaceIds = marketplaces.stream()
                    .map(com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity::getId)
                    .toList();
        }
    }

    @Column(name = "active")
    private Boolean active;

    @Column(name = "deleted", nullable = false)
    private Boolean deleted = false;

    @Column(name = "alert_enabled")
    private Boolean alertEnabled;

    // --- CORREÇÃO: Relacionamento com Categoria Restaurado ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    @JsonIgnore
    private CategoryEntity category;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // --- MÉTODOS DE COMPATIBILIDADE ---

    /**
     * Verifica se a URL aponta para um arquivo de vídeo.
     */
    public static boolean isVideoUrl(String url) {
        if (url == null || url.isBlank()) return false;
        String lower = url.toLowerCase().split("\\?")[0]; // ignora query params
        return lower.endsWith(".mp4") || lower.endsWith(".webm")
                || lower.endsWith(".avi") || lower.endsWith(".mov")
                || lower.endsWith(".mkv") || lower.endsWith(".ogg");
    }

    /**
     * Retorna a primeira URL da lista de mídias que NÃO seja vídeo.
     * Se todas forem vídeos, retorna a primeira URL como fallback.
     */
    public String getFirstImageUrl() {
        if (images == null || images.isEmpty()) return this.imageUrl;
        return images.stream()
                .filter(url -> !isVideoUrl(url))
                .findFirst()
                .orElse(images.stream().findFirst().orElse(null));
    }

    public String getImageUrl() {
        String first = getFirstImageUrl();
        return first != null ? first : this.imageUrl;
    }

    public String getMainImage() {
        return getImageUrl();
    }

    public void setImageUrl(String url) {
        if (this.images == null)
            this.images = new LinkedHashSet<>();
        if (url != null && !this.images.contains(url)) {
            this.images.add(url);
        }
        this.imageUrl = url; // Sincroniza o campo para projeções JPQL
    }

    // Método auxiliar exigido pelo ProductManagementController
    @JsonProperty("category")
    public UUID getCategoryId() {
        return categoryId != null ? categoryId : (category != null ? category.getId() : null);
    }

    @JsonProperty("category")
    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    @Column(unique = true)
    private String slug;

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
        if (createdAt == null)
            createdAt = LocalDateTime.now();
        if (updatedAt == null)
            updatedAt = LocalDateTime.now();
        if (active == null)
            active = true;
        if (deleted == null)
            deleted = false;
        if (alertEnabled == null)
            alertEnabled = false;
        if (images == null)
            images = new LinkedHashSet<>();
        // stockQuantity é transiente e calculado
        if (weight == null)
            weight = BigDecimal.ZERO;
        if (height == null)
            height = BigDecimal.ZERO;
        if (width == null)
            width = BigDecimal.ZERO;
        if (length == null)
            length = BigDecimal.ZERO;

        generateSlug();
        syncImageUrl();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        generateSlug();
        syncImageUrl();
    }

    // Heuristic slug generation if null
    private void generateSlug() {
        if (this.slug == null || this.slug.isEmpty()) {
            if (this.name != null) {
                // Remove acentos e caracteres especiais, converte para minúsculo e substitui espaços por hifen
                String normalized = java.text.Normalizer.normalize(this.name, java.text.Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "")
                        .toLowerCase();
                String safeName = normalized.replaceAll("[^a-z0-9]", "-").replaceAll("-+", "-").replaceAll("^-|-$", "");
                
                if (safeName.isEmpty())
                    safeName = "produto";
                    
                // Sufixo sempre incluído para garantir unicidade em nomes comuns ou conflitos com deletados
                String suffix = (this.id != null) ? this.id.toString().substring(0, 6)
                        : UUID.randomUUID().toString().substring(0, 6);
                this.slug = safeName + "-" + suffix.toLowerCase();
            }
        }
    }

    private void syncImageUrl() {
        if ((this.imageUrl == null || this.imageUrl.isEmpty()) && this.images != null && !this.images.isEmpty()) {
            this.imageUrl = getFirstImageUrl();
        }
    }

    // Explicit getters/setters for build compatibility
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    @JsonProperty("title")
    public String getName() {
        return name;
    }

    @JsonProperty("title")
    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    @JsonProperty("stock")
    public Integer getStockQuantity() {
        if (variants == null || variants.isEmpty()) return 0;
        return variants.stream()
                .filter(v -> v.getActive() != null && v.getActive())
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();
    }

    @JsonProperty("stock")
    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    // image_url uses explicit methods getImageUrl/setImageUrl already for single
    // string compatibility
    // but we should expose the list too
    public java.util.Set<String> getImages() {
        return images;
    }

    public void setImages(java.util.Set<String> images) {
        this.images = images;
    }

    public java.util.Set<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> getVariants() {
        return variants;
    }

    public void setVariants(
            java.util.Set<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> variants) {
        this.variants = variants;
    }

    public java.util.Set<com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity> getMarketplaces() {
        return marketplaces;
    }

    public void setMarketplaces(
            java.util.Set<com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity> marketplaces) {
        this.marketplaces = marketplaces;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }

    public Boolean getAlertEnabled() {
        return alertEnabled;
    }

    public void setAlertEnabled(Boolean alertEnabled) {
        this.alertEnabled = alertEnabled;
    }

    public CategoryEntity getCategory() {
        return category;
    }

    public void setCategory(CategoryEntity category) {
        this.category = category;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public BigDecimal getHeight() {
        return height;
    }

    public void setHeight(BigDecimal height) {
        this.height = height;
    }

    public BigDecimal getWidth() {
        return width;
    }

    public void setWidth(BigDecimal width) {
        this.width = width;
    }

    public BigDecimal getLength() {
        return length;
    }

    public void setLength(BigDecimal length) {
        this.length = length;
    }

    public BigDecimal getLastNotifiedPrice() {
        return lastNotifiedPrice;
    }

    public void setLastNotifiedPrice(BigDecimal lastNotifiedPrice) {
        this.lastNotifiedPrice = lastNotifiedPrice;
    }

    public UUID getParentVariantId() {
        return parentVariantId;
    }

    public void setParentVariantId(UUID parentVariantId) {
        this.parentVariantId = parentVariantId;
    }
}
