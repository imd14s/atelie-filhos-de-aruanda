package com.atelie.ecommerce.infrastructure.persistence.product;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "product_variants", indexes = {
    @Index(name = "idx_variants_product", columnList = "product_id"),
    @Index(name = "idx_variants_active", columnList = "active")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariantEntity {

    @Id
    private UUID id;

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
    @Builder.Default
    private Boolean isMain = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    @Builder.Default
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

    @JsonIgnore
    public String getImageUrl() {
        if (media == null || media.isEmpty()) return null;
        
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

    public void setImageUrl(String imageUrl) {
    }

    @JsonIgnore
    public Set<String> getImages() {
        if (media == null) return new java.util.LinkedHashSet<>();
        return media.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .map(m -> m.getUrl())
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }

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

    public ProductVariantEntity(ProductEntity product, String sku, String gtin, BigDecimal price, 
            Integer stockQuantity, String color, String size, boolean active) {
        this(product, sku, (product != null ? product.getName() : null), null, price, stockQuantity, 
             BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, active, true);
        this.gtin = gtin;
        this.color = color;
        this.size = size;
    }

    public ProductVariantEntity(ProductEntity product, String sku, String gtin, BigDecimal price, 
            Integer stockQuantity, String color, boolean active) {
        this(product, sku, gtin, price, stockQuantity, color, null, active);
    }

    public ProductVariantEntity(ProductEntity product, String sku, String name, String description, 
            BigDecimal price, Integer stockQuantity, boolean isMain) {
        this(product, sku, name, description, price, stockQuantity, 
             BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true, isMain);
    }

    public ProductVariantEntity(ProductEntity product, String sku, String name, String description, 
            int price, String attributes, boolean active) {
        this(product, sku, name, description, BigDecimal.valueOf(price), 0, 
             BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, active, false);
    }
}