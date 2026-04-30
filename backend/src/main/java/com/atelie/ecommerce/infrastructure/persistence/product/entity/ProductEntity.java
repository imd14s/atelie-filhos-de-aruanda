package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import jakarta.persistence.*;

import org.hibernate.annotations.BatchSize;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;

@Entity
@Table(name = "products")
public class ProductEntity {

	public ProductEntity() {}
    
	@Id
	@Column(name = "id")
	private UUID id;

	private boolean active;

	@Column(name = "alert_enabled")
	private boolean alertEnabled;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "category_id")
	private CategoryEntity category;

	@Column(name = "parent_variant_id")
	private UUID parentVariantId;

    @Transient
    private String title;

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

@org.hibernate.annotations.Formula("(SELECT COALESCE(SUM(v.stock), 0) FROM product_variants v WHERE v.product_id = id AND v.active = true)")
private Integer stock;

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (updatedAt == null)
			updatedAt = LocalDateTime.now();
		if (stock == null)
			stock = 0;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public ProductVariantEntity getMainVariant() {
		if (parentVariantId != null) {
            return variants.stream().filter(productVariant -> Objects.equals(productVariant.getId(), parentVariantId)).findFirst()
					.orElse(variants.isEmpty() ? null : variants.get(0));
		}
		return variants.stream().filter(ProductVariantEntity::getIsMain).findFirst()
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
			if (this.title != null) {
				main.setTitle(this.title);
			}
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
		ProductVariantEntity main = getMainVariant();
		if (main != null && main.getImageUrl() != null)
			return main.getImageUrl();

        Optional<ProductMediaEntity> cover = media.stream().filter(mediaItem -> Boolean.TRUE.equals(mediaItem.getIsCover()))
				.findFirst();
		if (cover.isPresent())
			return cover.get().getUrl();

        return media.stream().filter(mediaItem -> "IMAGE".equals(mediaItem.getType()))
            .sorted(Comparator.comparingInt(ProductMediaEntity::getSortOrder)).map(ProductMediaEntity::getUrl)
            .findFirst().orElse(null);
	}

	public Integer calculateTotalStock() {
		if (variants == null || variants.isEmpty())
			return 0;
		return variants.stream().filter(ProductVariantEntity::getActive)
            .map(productVariant -> productVariant.getStock() != null ? productVariant.getStock() : 0).reduce(0, Integer::sum);
	}

    public Set<String> getImages() {
        return media.stream().filter(mediaItem -> "IMAGE".equals(mediaItem.getType()))
            .sorted(Comparator.comparingInt(ProductMediaEntity::getSortOrder)).map(ProductMediaEntity::getUrl)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

	@Transient
	public String getFirstImageUrl() {
		return getMainImage();
	}


    public String getTitle() {
        if (getMainVariant() != null && getMainVariant().getTitle() != null) {
            return getMainVariant().getTitle();
        }
        return this.title;
    }

	public void setTitle(String title) {
		this.title = title;
		if (getMainVariant() != null) {
			getMainVariant().setTitle(title);
		}
	}


public void setPrice(BigDecimal price) {
ensureMainVariant().setPrice(price);
}

public void setDescription(String description) {
ensureMainVariant().setDescription(description);
}

public String getDescription() {
return getMainVariant() != null ? getMainVariant().getDescription() : null;
}

public void setWeight(BigDecimal weight) {
ensureMainVariant().setWeight(weight);
}

public void setHeight(BigDecimal height) {
ensureMainVariant().setHeight(height);
}


    public BigDecimal getPrice() {
        return getMainVariant() != null ? getMainVariant().getPrice() : BigDecimal.ZERO;
    }

    public BigDecimal getOriginalPrice() {
        return getMainVariant() != null ? getMainVariant().getOriginalPrice() : null;
    }

    public BigDecimal getWeight() {
        return getMainVariant() != null ? getMainVariant().getWeight() : null;
    }

    public BigDecimal getHeight() {
        return getMainVariant() != null ? getMainVariant().getHeight() : null;
    }

    public BigDecimal getWidth() {
        return getMainVariant() != null ? getMainVariant().getWidth() : null;
    }

    public BigDecimal getLength() {
        return getMainVariant() != null ? getMainVariant().getLength() : null;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isAlertEnabled() { return alertEnabled; }
    public void setAlertEnabled(boolean alertEnabled) { this.alertEnabled = alertEnabled; }
    public CategoryEntity getCategory() { return category; }
    public void setCategory(CategoryEntity category) { this.category = category; }
    public UUID getParentVariantId() { return parentVariantId; }
    public void setParentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; }
    public List<ProductVariantEntity> getVariants() { return variants; }
    public void setVariants(List<ProductVariantEntity> variants) { this.variants = variants; }
    public Set<ProductMediaEntity> getMedia() { return media; }
    public void setMedia(Set<ProductMediaEntity> media) { this.media = media; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public BigDecimal getLastNotifiedPrice() { return lastNotifiedPrice; }
    public void setLastNotifiedPrice(BigDecimal lastNotifiedPrice) { this.lastNotifiedPrice = lastNotifiedPrice; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

    public static ProductEntityBuilder builder() { return new ProductEntityBuilder(); }

public static class ProductEntityBuilder {
private UUID id;
private boolean active;
private boolean alertEnabled;
private CategoryEntity category;
private UUID parentVariantId;
private List<ProductVariantEntity> variants;
private Set<ProductMediaEntity> media;
private String title;

public ProductEntityBuilder id(UUID id) { this.id = id; return this; }
public ProductEntityBuilder active(boolean active) { this.active = active; return this; }
public ProductEntityBuilder alertEnabled(boolean alertEnabled) { this.alertEnabled = alertEnabled; return this; }
public ProductEntityBuilder category(CategoryEntity category) { this.category = category; return this; }
public ProductEntityBuilder parentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; return this; }
public ProductEntityBuilder variants(List<ProductVariantEntity> variants) { this.variants = variants; return this; }
public ProductEntityBuilder media(Set<ProductMediaEntity> media) { this.media = media; return this; }
public ProductEntityBuilder title(String title) { this.title = title; return this; }
public ProductEntityBuilder price(BigDecimal price) { return this; }

        public ProductEntity build() {
            ProductEntity entity = new ProductEntity();
            entity.setId(id);
            entity.setActive(active);
            entity.setAlertEnabled(alertEnabled);
            entity.setCategory(category);
            entity.setParentVariantId(parentVariantId);
            entity.setVariants(variants != null ? variants : new ArrayList<>());
            entity.setMedia(media != null ? media : new HashSet<>());
            if (title != null) entity.setTitle(title);
            return entity;
        }
    }
}

