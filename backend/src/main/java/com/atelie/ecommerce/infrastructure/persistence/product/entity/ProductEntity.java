package com.atelie.ecommerce.infrastructure.persistence.product.entity;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.annotations.BatchSize;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductEntity {

    @Builder
    public ProductEntity(UUID id, Boolean active, Boolean alertEnabled, CategoryEntity category,
                         UUID parentVariantId, List<ProductVariantEntity> variants,
                         Set<ProductMediaEntity> media,
                         LocalDateTime createdAt, LocalDateTime updatedAt, BigDecimal lastNotifiedPrice,
                         String name, String description, BigDecimal price, BigDecimal originalPrice,
                         BigDecimal weight, BigDecimal height, BigDecimal width, BigDecimal length,
                         Integer stock) {
        this.productId = id;
        this.active = active != null ? active : false;
        this.alertEnabled = alertEnabled != null ? alertEnabled : false;
        this.category = category;
        this.parentVariantId = parentVariantId;
        this.variants = variants != null ? variants : new ArrayList<>();
        if (this.variants == null) this.variants = new ArrayList<>();
        this.media = media != null ? media : new HashSet<>();
        if (this.media == null) this.media = new HashSet<>();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastNotifiedPrice = lastNotifiedPrice;
        this.name = name;
        this.description = description;
        this.price = price != null ? price : BigDecimal.ZERO;
        this.originalPrice = originalPrice;
        this.weight = weight;
        this.height = height;
        this.width = width;
        this.length = length;
        this.stock = stock != null ? stock : 0;
    }

    @Id
    @Column(name = "id")
    private UUID productId;

    // Compatibility getters/setters for Checkstyle compliance
    public UUID getId() { return productId; }
    public void setId(UUID id) { this.productId = id; }

    private boolean active;

    @Column(name = "alert_enabled")
    private boolean alertEnabled;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private CategoryEntity category;

    @Column(name = "parent_variant_id")
    private UUID parentVariantId;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @BatchSize(size = 20)
    private List<ProductVariantEntity> variants = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @BatchSize(size = 20)
    private Set<ProductMediaEntity> media = new HashSet<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "last_notified_price")
    private BigDecimal lastNotifiedPrice;

    // Persistent fields (Box data)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal price = BigDecimal.ZERO;

    @Column(name = "original_price")
    private BigDecimal originalPrice;

    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;

    @Column(name = "stock_quantity")
    private Integer stock = 0;

    public ProductVariantEntity getMainVariant() {
        if (parentVariantId != null) {
            return variants.stream()
                    .filter(v -> Objects.equals(v.getId(), parentVariantId))
                    .findFirst()
                    .orElse(variants.isEmpty() ? null : variants.get(0));
        }
        return variants.stream()
                .filter(ProductVariantEntity::getIsMain)
                .findFirst()
                .orElse(variants.isEmpty() ? null : variants.get(0));
    }

    public ProductVariantEntity ensureMainVariant() {
        ProductVariantEntity main = getMainVariant();
        if (main == null) {
            main = new ProductVariantEntity();
            main.setProduct(this);
            main.setId(UUID.randomUUID());
            main.setIsMain(true);
            main.setActive(true);
            variants.add(main);
        }
        return main;
    }

    @Transient
    public String getImageUrl() {
        return getMainImage();
    }

    @Transient
    public String getMainImage() {
        // First try the main variant's image
        ProductVariantEntity main = getMainVariant();
        if (main != null && main.getImageUrl() != null) return main.getImageUrl();
        
        // Then try the product's own cover media
        Optional<ProductMediaEntity> cover = media.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsCover()))
                .findFirst();
        if (cover.isPresent()) return cover.get().getUrl();
        
        // Finally, the first image in the media list
        return media.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .sorted(Comparator.comparingInt(ProductMediaEntity::getSortOrder))
                .map(ProductMediaEntity::getUrl)
                .findFirst()
                .orElse(null);
    }

    public Integer calculateTotalStock() {
        if (variants == null || variants.isEmpty()) return 0;
        return variants.stream()
                .filter(ProductVariantEntity::getActive)
                .map(v -> v.getStock() != null ? v.getStock() : 0)
                .reduce(0, Integer::sum);
    }

    public Set<String> getImages() {
        return media.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .sorted(Comparator.comparingInt(ProductMediaEntity::getSortOrder))
                .map(ProductMediaEntity::getUrl)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Transient
    public String getFirstImageUrl() {
        return getMainImage();
    }

    @Transient
    public UUID getCategoryId() {
        return this.category != null ? this.category.getId() : null;
    }
}
