package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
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
        this.variants = new java.util.LinkedHashSet<>();
        this.marketplaces = new java.util.HashSet<>();
    }

    public ProductEntity(UUID id, CategoryEntity category, Boolean active) {
        this();
        this.id = id;
        this.category = category;
        this.active = active;
    }

    @Id
    private UUID id;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private Set<ProductMediaEntity> media = new LinkedHashSet<>();

    @Column(name = "last_notified_price")
    private BigDecimal lastNotifiedPrice;

    @Column(name = "parent_variant_id")
    private UUID parentVariantId;

    @Column(name = "active")
    private Boolean active;


    @Column(name = "deleted", nullable = false)
    private Boolean deleted = false;

    @Column(name = "alert_enabled")
    private Boolean alertEnabled;

    // --- Campos de Compatibilidade (Não persistidos aqui, apenas para setters/getters externos) ---
    @Transient
    private String name;
    @Transient
    private String description;
    @Transient
    private BigDecimal price;
    @Transient
    private BigDecimal originalPrice;
    @Transient
    private Integer stockQuantity;
    @Transient
    private BigDecimal weight;
    @Transient
    private BigDecimal height;
    @Transient
    private BigDecimal width;
    @Transient
    private BigDecimal length;

    // --- CORREÇÃO: Relacionamento com Categoria Restaurado ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    @JsonIgnore
    private CategoryEntity category;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> variants = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "product_marketplaces",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "provider_id")
    )
    private Set<com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity> marketplaces = new HashSet<>();

    // --- MÉTODOS DE DELEGAÇÃO ---

    @JsonIgnore
    public com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity getMainVariant() {
        if (variants == null || variants.isEmpty()) return null;
        return variants.stream()
                .filter(v -> v.getIsMain() != null && v.getIsMain())
                .findFirst()
                .orElse(variants.iterator().next());
    }

    @JsonProperty("title")
    public String getName() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getName() : null;
    }

    public String getDescription() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getDescription() : null;
    }

    public void setName(String name) {
        ensureMainVariant().setName(name);
    }

    public void setDescription(String description) {
        ensureMainVariant().setDescription(description);
    }

    private ProductVariantEntity ensureMainVariant() {
        ProductVariantEntity main = getMainVariant();
        if (main == null) {
            main = new ProductVariantEntity();
            main.setId(java.util.UUID.randomUUID());
            main.setProduct(this);
            main.setIsMain(true);
            main.setActive(true);
            main.setSku("TEMP-" + java.util.UUID.randomUUID().toString().substring(0, 8));
            if (this.variants == null) this.variants = new HashSet<>();
            this.variants.add(main);
        }
        return main;
    }

    public BigDecimal getPrice() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getPrice() : null;
    }

    public void setPrice(BigDecimal price) {
        ensureMainVariant().setPrice(price);
    }

    public BigDecimal getOriginalPrice() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getOriginalPrice() : null;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        if (main != null) main.setOriginalPrice(originalPrice);
    }

    @JsonProperty("stock")
    public Integer getStockQuantity() {
        if (variants == null || variants.isEmpty()) return 0;
        return variants.stream()
                .filter(v -> v.getActive() != null && v.getActive())
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();
    }

    public BigDecimal getWeight() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getWeight() : BigDecimal.ZERO;
    }

    public BigDecimal getHeight() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getHeight() : BigDecimal.ZERO;
    }

    public BigDecimal getWidth() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getWidth() : BigDecimal.ZERO;
    }

    public BigDecimal getLength() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getLength() : BigDecimal.ZERO;
    }

    // Métodos legados para compatibilidade com serviços - Devem ser evitados em novas implementações
    public void setImageUrl(String imageUrl) {
        // Ignorado no nível de produto, pois vem das variantes
    }

    public void setImages(Set<String> images) {
        // Ignorado no nível de produto, pois vem das variantes
    }

    public void setStockQuantity(Integer quantity) {
        ensureMainVariant().setStockQuantity(quantity);
    }

    public void setWeight(BigDecimal weight) {
        ensureMainVariant().setWeight(weight);
    }

    public void setHeight(BigDecimal height) {
        ensureMainVariant().setHeight(height);
    }

    public void setWidth(BigDecimal width) {
        ensureMainVariant().setWidth(width);
    }

    public void setLength(BigDecimal length) {
        ensureMainVariant().setLength(length);
    }

    @JsonProperty("discountPercentage")
    public Integer getDiscountPercentage() {
        BigDecimal p = getPrice();
        BigDecimal op = getOriginalPrice();
        if (p != null && op != null && op.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = op.subtract(p);
            return discount.multiply(new BigDecimal("100"))
                    .divide(op, 0, java.math.RoundingMode.HALF_UP)
                    .intValue();
        }
        return null;
    }

    public String getImageUrl() {
        if (media == null || media.isEmpty()) return null;
        return media.stream()
                .filter(ProductMediaEntity::getIsCover)
                .map(ProductMediaEntity::getUrl)
                .findFirst()
                .orElse(media.stream()
                        .filter(m -> "IMAGE".equals(m.getType()))
                        .map(ProductMediaEntity::getUrl)
                        .findFirst()
                        .orElse(null));
    }

    public String getMainImage() {
        return getImageUrl();
    }

    public String getFirstImageUrl() {
        return getImageUrl();
    }

    public boolean isVideoUrl(String url) {
        if (url == null || media == null) return false;
        return media.stream()
                .filter(m -> url.equals(m.getUrl()))
                .anyMatch(m -> "VIDEO".equals(m.getType()));
    }

    public void setCategoryId(UUID categoryId) {
        // Apenas para compatibilidade se o JSON vier com categoryId direto
    }

    public void setMarketplaceIds(java.util.List<UUID> ids) {
        // Apenas para compatibilidade
    }

    public java.util.List<UUID> getMarketplaceIds() {
        if (marketplaces == null) return java.util.Collections.emptyList();
        return marketplaces.stream().map(com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity::getId).collect(java.util.stream.Collectors.toList());
    }

    public Set<String> getImages() {
        if (media == null) return new java.util.LinkedHashSet<>();
        return media.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .map(ProductMediaEntity::getUrl)
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    @JsonProperty("category")
    public UUID getCategoryId() {
        return category != null ? category.getId() : null;
    }

    @Column(unique = true)
    private String slug;

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (active == null) active = true;
        if (deleted == null) deleted = false;
        if (alertEnabled == null) alertEnabled = false;
        generateSlug();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        generateSlug();
    }

    public void generateSlug() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        String baseName = (main != null && main.getName() != null) ? main.getName() : "produto";
        
        if ((this.slug == null || this.slug.isEmpty())) {
            String normalized = java.text.Normalizer.normalize(baseName, java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "")
                    .toLowerCase();
            String safeName = normalized.replaceAll("[^a-z0-9]", "-").replaceAll("-+", "-").replaceAll("^-|-$", "");
            if (safeName.isEmpty()) safeName = "produto";
            
            String suffix = (this.id != null) ? this.id.toString().substring(0, 6) : UUID.randomUUID().toString().substring(0, 6);
            this.slug = safeName + "-" + suffix.toLowerCase();
        }
    }
}
