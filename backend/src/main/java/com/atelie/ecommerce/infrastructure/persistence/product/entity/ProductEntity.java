package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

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
public class ProductEntity {

    @Id
    private UUID id;

    @Column(unique = true)
    private String slug;

    private boolean active;

    @Column(name = "alert_enabled")
    private boolean alertEnabled;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private CategoryEntity category;

    @Column(name = "parent_variant_id")
    private UUID parentVariantId;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    @BatchSize(size = 20)
    private List<ProductVariantEntity> variants = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    @BatchSize(size = 20)
    private Set<ProductMediaEntity> media = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "product_marketplaces",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "marketplace_id")
    )
    @Builder.Default
    private Set<ServiceProviderEntity> marketplaces = new HashSet<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "last_notified_price")
    private BigDecimal lastNotifiedPrice;

    public void generateSlug() {
        if (this.slug == null || this.slug.isEmpty()) {
            this.slug = getName().toLowerCase()
                    .replaceAll("[^a-z0-9\\s]", "")
                    .replaceAll("\\s+", "-") + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
    }

    public ProductVariantEntity getMainVariant() {
        if (parentVariantId != null) {
            return variants.stream()
                    .filter(v -> v.getId().equals(parentVariantId))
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
            main.setIsMain(true);
            main.setActive(true);
            variants.add(main);
        }
        return main;
    }

    @Transient
    public String getName() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getName() : null;
    }

    public void setName(String name) {
        ensureMainVariant().setName(name);
    }

    @Transient
    public String getDescription() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getDescription() : null;
    }

    public void setDescription(String description) {
        ensureMainVariant().setDescription(description);
    }

    @Transient
    public BigDecimal getPrice() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getPrice() : BigDecimal.ZERO;
    }

    public void setPrice(BigDecimal price) {
        ensureMainVariant().setPrice(price);
    }

    @Transient
    public BigDecimal getOriginalPrice() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getOriginalPrice() : null;
    }

    public void setOriginalPrice(BigDecimal price) {
        ensureMainVariant().setOriginalPrice(price);
    }

    @Transient
    public String getImageUrl() {
        return getMainImage();
    }

    @Transient
    public String getMainImage() {
        ProductVariantEntity main = getMainVariant();
        if (main != null && main.getImageUrl() != null) return main.getImageUrl();
        
        Optional<ProductMediaEntity> cover = media.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsCover()))
                .findFirst();
        if (cover.isPresent()) return cover.get().getUrl();
        
        return media.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .sorted(Comparator.comparingInt(ProductMediaEntity::getSortOrder))
                .map(ProductMediaEntity::getUrl)
                .findFirst()
                .orElse(null);
    }

    public void setImageUrl(String imageUrl) {
        ensureMainVariant().setImageUrl(imageUrl);
    }

    @Transient
    public Integer getStockQuantity() {
        return calculateTotalStockQuantity();
    }

    public void setStockQuantity(Integer quantity) {
        ensureMainVariant().setStockQuantity(quantity);
    }

    @Transient
    public BigDecimal getWeight() { 
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getWeight() : null;
    }

    public void setWeight(BigDecimal weight) {
        ensureMainVariant().setWeight(weight);
    }

    @Transient
    public BigDecimal getHeight() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getHeight() : null;
    }

    public void setHeight(BigDecimal height) {
        ensureMainVariant().setHeight(height);
    }

    @Transient
    public BigDecimal getWidth() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getWidth() : null;
    }

    public void setWidth(BigDecimal width) {
        ensureMainVariant().setWidth(width);
    }

    @Transient
    public BigDecimal getLength() {
        ProductVariantEntity main = getMainVariant();
        return main != null ? main.getLength() : null;
    }

    public void setLength(BigDecimal length) {
        ensureMainVariant().setLength(length);
    }

    public Integer calculateTotalStockQuantity() {
        if (variants == null || variants.isEmpty()) return 0;
        return variants.stream()
                .filter(ProductVariantEntity::getActive)
                .map(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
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
