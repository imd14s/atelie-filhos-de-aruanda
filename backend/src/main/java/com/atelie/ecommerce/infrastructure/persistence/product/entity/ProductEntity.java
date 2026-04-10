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
public class ProductEntity {

    @Builder
    public ProductEntity(UUID id, Boolean active, Boolean alertEnabled, CategoryEntity category,
                         UUID parentVariantId, List<ProductVariantEntity> variants,
                         Set<ProductMediaEntity> media, Set<ServiceProviderEntity> marketplaces,
                         LocalDateTime createdAt, LocalDateTime updatedAt, BigDecimal lastNotifiedPrice,
                         String name, String description, BigDecimal price, BigDecimal originalPrice,
                         BigDecimal weight, BigDecimal height, BigDecimal width, BigDecimal length,
                         Integer stockQuantity) {
        this.id = id;
        this.active = active != null ? active : false;
        this.alertEnabled = alertEnabled != null ? alertEnabled : false;
        this.category = category;
        this.parentVariantId = parentVariantId;
        this.variants = variants != null ? variants : new ArrayList<>();
        if (this.variants == null) this.variants = new ArrayList<>();
        this.media = media != null ? media : new HashSet<>();
        if (this.media == null) this.media = new HashSet<>();
        this.marketplaces = marketplaces != null ? marketplaces : new HashSet<>();
        if (this.marketplaces == null) this.marketplaces = new HashSet<>();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastNotifiedPrice = lastNotifiedPrice;

        if (name != null) setName(name);
        if (description != null) setDescription(description);
        if (price != null) setPrice(price);
        if (originalPrice != null) setOriginalPrice(originalPrice);
        if (weight != null) setWeight(weight);
        if (height != null) setHeight(height);
        if (width != null) setWidth(width);
        if (length != null) setLength(length);
        if (stockQuantity != null) setStockQuantity(stockQuantity);
    }

    @Id
    private UUID id;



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

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "product_marketplaces",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "provider_id")
    )
    private Set<ServiceProviderEntity> marketplaces = new HashSet<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

@Column(name = "last_notified_price")
  private BigDecimal lastNotifiedPrice;

  public BigDecimal getLastNotifiedPrice() {
    return lastNotifiedPrice;
  }

  public void setLastNotifiedPrice(BigDecimal lastNotifiedPrice) {
    this.lastNotifiedPrice = lastNotifiedPrice;
  }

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
