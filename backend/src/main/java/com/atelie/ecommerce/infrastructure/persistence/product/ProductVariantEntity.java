package com.atelie.ecommerce.infrastructure.persistence.product;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Set;
import java.util.Collection;
import java.util.LinkedHashSet;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "product_variants", indexes = {
    @Index(name = "idx_variants_product", columnList = "product_id"),
    @Index(name = "idx_variants_active", columnList = "active")
})
public class ProductVariantEntity {

    @Id
    private UUID id;

    public ProductVariantEntity() {
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private ProductEntity product;

    @Column(nullable = false, unique = true)
    private String sku;

    private String gtin;

    private BigDecimal price;

    @Column(name = "original_price")
    private BigDecimal originalPrice;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    @JsonProperty("title")
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;

    private String color;
    private String size;

    @Column(name = "is_main", nullable = false)
    private Boolean isMain = false;

    @Column(nullable = false)
    private Boolean active = true;

    @OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private Set<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity> media = new LinkedHashSet<>();

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) this.id = java.util.UUID.randomUUID();
        if (this.sku == null || this.sku.isBlank()) {
            this.sku = "AUTO-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        }
        if (this.stockQuantity == null)
            this.stockQuantity = 0;
        if (this.active == null)
            this.active = true;
        if (this.isMain == null)
            this.isMain = false;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // Explicit getters/setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public ProductEntity getProduct() { return product; }
    public void setProduct(ProductEntity product) { this.product = product; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getGtin() { return gtin; }
    public void setGtin(String gtin) { this.gtin = gtin; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }

    public BigDecimal getHeight() { return height; }
    public void setHeight(BigDecimal height) { this.height = height; }

    public BigDecimal getWidth() { return width; }
    public void setWidth(BigDecimal width) { this.width = width; }

    public BigDecimal getLength() { return length; }
    public void setLength(BigDecimal length) { this.length = length; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public Boolean getIsMain() { return isMain; }
    public void setIsMain(Boolean isMain) { this.isMain = isMain; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public Set<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity> getMedia() { return media; }
    public void setMedia(Set<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity> media) { this.media = media; }

    /**
     * Helper para obter a URL da imagem de capa ou a primeira imagem disponível.
     */
    @JsonIgnore
    public String getImageUrl() {
        if (media == null || media.isEmpty()) return null;
        
        // Priorizar o que está marcado como cover (garantindo que não seja vídeo por segurança extra)
        return media.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsCover()) && !"VIDEO".equals(m.getType()))
                .map(m -> m.getUrl())
                .findFirst()
                .orElse(media.stream()
                        .filter(m -> "IMAGE".equals(m.getType()))
                        .map(m -> m.getUrl())
                        .findFirst()
                        .orElse(null));
    }

    @JsonIgnore
    public Set<String> getImages() {
        if (media == null) return new java.util.LinkedHashSet<>();
        return media.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .map(m -> m.getUrl())
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // Constructors
    public ProductVariantEntity(ProductEntity product, String sku, String name, String description,
            BigDecimal price, Integer stockQuantity, BigDecimal weight, BigDecimal height,
            BigDecimal width, BigDecimal length, Boolean active, Boolean isMain) {
        this.id = java.util.UUID.randomUUID();
        this.product = product;
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.weight = weight;
        this.height = height;
        this.width = width;
        this.length = length;
        this.active = active;
        this.isMain = isMain;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor de compatibilidade (8 argumentos) - USADO PELO ProductService
    public ProductVariantEntity(ProductEntity product, String sku, String gtin, BigDecimal price, 
            Integer stockQuantity, String color, String size, boolean active) {
        this(product, sku, (product != null ? product.getName() : null), null, price, stockQuantity, 
             BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, active, true);
        this.gtin = gtin;
        this.color = color;
        this.size = size;
    }

    // Constructor de compatibilidade (7 argumentos) - USADO POR OrderController e InventoryController Tests
    public ProductVariantEntity(ProductEntity product, String sku, String gtin, BigDecimal price, 
            Integer stockQuantity, String color, boolean active) {
        this(product, sku, gtin, price, stockQuantity, color, null, active);
    }

    // Constructor de compatibilidade (7 argumentos) - USADO POR JsonbReproductionTest
    public ProductVariantEntity(ProductEntity product, String sku, String name, String description, 
            BigDecimal price, Integer stockQuantity, boolean isMain) {
        this(product, sku, name, description, price, stockQuantity, 
             BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true, isMain);
    }

    // Constructor de compatibilidade (7 argumentos) - Variação para tipos específicos (int vs BigDecimal)
    public ProductVariantEntity(ProductEntity product, String sku, String name, String description, 
            int price, String attributes, boolean active) {
        this(product, sku, name, description, BigDecimal.valueOf(price), 0, 
             BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, active, false);
    }

    public void setImageUrl(String url) {
        if (url == null || url.isBlank()) return;
        
        // Remove capas antigas e marca esta como capa se já existir ou cria nova
        boolean found = false;
        for (var m : media) {
            if (url.equals(m.getUrl())) {
                m.setIsCover(true);
                found = true;
            } else if (m.getIsCover() != null && m.getIsCover()) {
                m.setIsCover(false);
            }
        }

        if (!found) {
            var m = com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity.builder()
                    .url(url)
                    .type("IMAGE")
                    .isCover(true)
                    .sortOrder(0)
                    .variant(this)
                    .product(this.product)
                    .build();
            this.media.add(m);
        }
    }

    public void setImages(java.util.Collection<String> images) {
        if (images == null) {
            this.media.clear();
            return;
        }

        // Remove o que não está na nova lista
        this.media.removeIf(m -> !images.contains(m.getUrl()));

        // Adiciona o que é novo
        int order = 0;
        for (String url : images) {
            final int currentOrder = order++;
            this.media.stream()
                .filter(m -> url.equals(m.getUrl()))
                .findFirst()
                .ifPresentOrElse(
                    m -> m.setSortOrder(currentOrder),
                    () -> {
                        var m = com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity.builder()
                                .url(url)
                                .type("IMAGE")
                                .isCover(false)
                                .sortOrder(currentOrder)
                                .variant(this)
                                .product(this.product)
                                .build();
                        this.media.add(m);
                    }
                );
        }
    }
}
