package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import lombok.*;

import jakarta.persistence.*;

import org.hibernate.annotations.BatchSize;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductEntity {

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

	@Builder.Default
	@OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@BatchSize(size = 20)
	private List<ProductVariantEntity> variants = new ArrayList<>();

	@Builder.Default
	@OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@BatchSize(size = 20)
	private Set<ProductMediaEntity> media = new HashSet<>();

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "last_notified_price")
	private BigDecimal lastNotifiedPrice;

	private String title;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Builder.Default
	private BigDecimal price = BigDecimal.ZERO;

	@Column(name = "original_price")
	private BigDecimal originalPrice;

	private BigDecimal weight;
	private BigDecimal height;
	private BigDecimal width;
	private BigDecimal length;

	@org.hibernate.annotations.Formula("(SELECT COALESCE(SUM(v.stock_quantity), 0) FROM product_variants v WHERE v.product_id = id AND v.active = true)")
	private Integer stock;

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (updatedAt == null)
			updatedAt = LocalDateTime.now();
		if (price == null)
			price = BigDecimal.ZERO;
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
        return getMainVariant() != null ? getMainVariant().getTitle() : null;
    }

}

