package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class ProductEntity {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID id;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity category;

    @Column(nullable = false)
    private Boolean active;

    @Column(nullable = false)
    @Builder.Default
    private Boolean deleted = false;
    
    @Column(name = "alert_enabled")
    @Builder.Default
    private Boolean alertEnabled = false;

    @Column(name = "parent_variant_id")
    private UUID parentVariantId;

    @Column(name = "last_notified_price")
    private BigDecimal lastNotifiedPrice;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<ProductVariantEntity> variants = new LinkedHashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<ProductMediaEntity> media = new LinkedHashSet<>();

    // Construtores de compatibilidade para testes
    public ProductEntity(UUID id, com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity category, Boolean active) {
        this.id = id;
        this.category = category;
        this.active = active;
        this.deleted = false;
        this.alertEnabled = false;
        this.variants = new LinkedHashSet<>();
        this.media = new LinkedHashSet<>();
    }

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "product_marketplaces", joinColumns = @JoinColumn(name = "product_id"), inverseJoinColumns = @JoinColumn(name = "provider_id"))
    @Builder.Default
    private Set<com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity> marketplaces = new HashSet<>();

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Métodos dinâmicos para prover vista unificada do produto (Proxy para variantes)
    public com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity getMainVariant() {
        if (variants == null || variants.isEmpty()) return null;
        
        // 1. Tenta pelo parentVariantId se existir
        if (parentVariantId != null) {
            var found = variants.stream()
                    .filter(java.util.Objects::nonNull)
                    .filter(v -> v.getId() != null && v.getId().equals(parentVariantId))
                    .findFirst()
                    .orElse(null);
            if (found != null) return found;
        }
        
        // 2. Tenta por isMain
        var main = variants.stream()
                .filter(java.util.Objects::nonNull)
                .filter(v -> Boolean.TRUE.equals(v.getIsMain()))
                .findFirst()
                .orElse(null);
        if (main != null) return main;

        // 3. Fallback final: Primeira ativa ou simplesmente a primeira
        return variants.stream()
                .filter(java.util.Objects::nonNull)
                .filter(v -> v.getActive() == null || v.getActive())
                .findFirst()
                .orElse(variants.iterator().next());
    }
    @JsonProperty("title")
    public String getName() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getName() : null;
    }

    public void setName(String name) {
        ensureMainVariant().setName(name);
    }


    @JsonProperty("description")
    public String getDescription() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getDescription() : null;
    }

    public void setDescription(String description) {
        ensureMainVariant().setDescription(description);
    }

    public ProductVariantEntity ensureMainVariant() {
        ProductVariantEntity main = getMainVariant();
        if (main == null) {
            main = new ProductVariantEntity();
            main.setProduct(this);
            main.setIsMain(true);
            main.setActive(true);
            if (this.variants == null) this.variants = new LinkedHashSet<>();
            this.variants.add(main);
        }
        return main;
    }

    @JsonProperty("price")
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
        ensureMainVariant().setOriginalPrice(originalPrice);
    }

    @JsonProperty("stock")
    public Integer calculateTotalStockQuantity() {
        try {
            if (variants == null || variants.isEmpty()) {
                return 0;
            }
            return variants.stream()
                    .filter(v -> v.getActive() != null && v.getActive())
                    .mapToInt(v -> {
                        if (v == null) return 0;
                        Integer s = v.getStockQuantity();
                        return s != null ? s : 0;
                    })
                    .sum();
        } catch (Exception e) {
            // Log de erro estático ou via SLF4J se disponível na classe
            return 0;
        }
    }

    public BigDecimal getWeight() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getWeight() : null;
    }

    public BigDecimal getHeight() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getHeight() : null;
    }

    public BigDecimal getWidth() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getWidth() : null;
    }

    public BigDecimal getLength() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        return main != null ? main.getLength() : null;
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

    @JsonIgnore
    public Set<ProductMediaEntity> getAllMedia() {
        Set<ProductMediaEntity> allMedia = new LinkedHashSet<>();
        // Inclui mídia direta do produto (caso exista)
        if (this.media != null) {
            allMedia.addAll(this.media);
        }
        // Inclui mídia das variantes
        if (this.variants != null && !this.variants.isEmpty()) {
            this.variants.stream()
                    .filter(java.util.Objects::nonNull)
                    .filter(v -> v.getMedia() != null)
                    .flatMap(v -> v.getMedia().stream())
                    .forEach(allMedia::add);
        }
        return allMedia;
    }

    public String getImageUrl() {
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity main = getMainVariant();
        if (main != null) {
            String url = main.getImageUrl();
            if (url != null) return url;
        }

        // Tries product-level imageUrl field (deprecated but used in tests)
        // If not present, tries from media
        Set<ProductMediaEntity> currentMedia = getAllMedia();
        if (currentMedia.isEmpty()) return null;
        
        return currentMedia.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsCover()))
                .map(ProductMediaEntity::getUrl)
                .findFirst()
                .orElse(currentMedia.stream()
                        .filter(m -> m.getType() == null || "IMAGE".equals(m.getType()))
                        .map(ProductMediaEntity::getUrl)
                        .findFirst()
                        .orElse(null));
    }

    public void setImageUrl(String url) {
        if (url == null) return;
        ProductVariantEntity main = ensureMainVariant();
        if (main.getMedia() == null) main.setMedia(new LinkedHashSet<>());
        
        boolean exists = main.getMedia().stream().anyMatch(m -> url.equals(m.getUrl()));
        if (!exists) {
            ProductMediaEntity media = ProductMediaEntity.builder()
                    .product(this)
                    .variant(main)
                    .url(url)
                    .type("IMAGE")
                    .isCover(true)
                    .sortOrder(0)
                    .build();
            main.getMedia().add(media);
        }
    }

    public String getMainImage() {
        return getImageUrl();
    }

    public String getFirstImageUrl() {
        return getImageUrl();
    }

    public boolean isVideoUrl(String url) {
        if (url == null) return false;
        return getMedia().stream()
                .filter(m -> url.equals(m.getUrl()))
                .anyMatch(m -> "VIDEO".equals(m.getType()));
    }

    public void setCategoryId(UUID categoryId) {
        // Compatibilidade JSON
    }

    public void setMarketplaceIds(List<UUID> ids) {
        // Compatibilidade
    }

    public List<UUID> getMarketplaceIds() {
        if (marketplaces == null) return Collections.emptyList();
        return marketplaces.stream()
                .map(com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity::getId)
                .collect(Collectors.toList());
    }

    @JsonProperty("images")
    public List<String> getImagesList() {
        return getAllMedia().stream()
                .filter(m -> m.getType() == null || "IMAGE".equals(m.getType()))
                .map(ProductMediaEntity::getUrl)
                .collect(Collectors.toList());
    }

    public Set<String> getImages() {
        return new LinkedHashSet<>(getImagesList());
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
        String baseName = (main != null && main.getName() != null) ? main.getName() : (getName() != null ? getName() : "produto");
        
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
