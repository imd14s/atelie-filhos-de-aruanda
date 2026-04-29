package com.atelie.ecommerce.infrastructure.persistence.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "product_variants", indexes = {
		@Index(name = "idx_variants_product", columnList = "product_id"),
		@Index(name = "idx_variants_active", columnList = "active")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariantEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id", nullable = false)
	@JsonIgnore
	private ProductEntity product;

	@Column(name = "product_sku", nullable = false, unique = true)
	private String sku;

	@Column(name = "product_gtin")
	private String gtin;

	private BigDecimal price;

	@Column(name = "original_price")
	private BigDecimal originalPrice;

	@Column(name = "stock_quantity", nullable = false)
	private Integer stock;

	@JsonProperty("title")
	@Column(name = "variant_name")
	private String title;

	@Column(name = "variant_description", columnDefinition = "TEXT")
	private String description;

	private BigDecimal weight;
	private BigDecimal height;
	private BigDecimal width;
	private BigDecimal length;
	private BigDecimal lastNotifiedPrice;

	@Column(name = "variant_color")
	private String color;

	@Column(name = "variant_size")
	private String size;

	@Column(name = "is_main", nullable = false)
	@Builder.Default
	private Boolean isMain = false;

	@Column(nullable = false)
	@Builder.Default
	private Boolean active = true;

	@Builder.Default
	@OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("sortOrder ASC")
	private Set<ProductMediaEntity> media = new LinkedHashSet<>();

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	public void prePersist() {
		if (this.id == null)
			this.id = UUID.randomUUID();
		if (this.sku == null || this.sku.isBlank()) {
			this.sku = "AUTO-" + UUID.randomUUID().toString().substring(0, 8);
		}
		if (this.stock == null)
			this.stock = 0;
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
		if (media == null || media.isEmpty())
			return null;

        return media.stream().filter(mediaItem -> Boolean.TRUE.equals(mediaItem.getIsCover()) && !"VIDEO".equals(mediaItem.getType()))
            .map(ProductMediaEntity::getUrl).findFirst().orElse(media.stream().filter(mediaItem -> "IMAGE".equals(mediaItem.getType()))
            .map(ProductMediaEntity::getUrl).findFirst().orElse(null));
	}

	@JsonIgnore
	public Set<String> getImages() {
		if (media == null)
			return new LinkedHashSet<>();
        return media.stream().filter(mediaItem -> "IMAGE".equals(mediaItem.getType())).map(ProductMediaEntity::getUrl)
				.collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
	}

	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public BigDecimal getLastNotifiedPrice() { return lastNotifiedPrice; }
	public void setLastNotifiedPrice(BigDecimal lastNotifiedPrice) { this.lastNotifiedPrice = lastNotifiedPrice; }

	// Construtor para compatibilidade com testes e legado
	public ProductVariantEntity(ProductEntity product, String sku, String title, String description, BigDecimal price,
			Integer stock, BigDecimal weight, BigDecimal height, BigDecimal width, BigDecimal length, Boolean active,
			Boolean isMain) {
		this.id = UUID.randomUUID();
		this.product = product;
		this.sku = sku;
		this.title = title;
		this.description = description;
		this.price = price;
		this.stock = stock;
		this.weight = weight;
		this.height = height;
		this.width = width;
		this.length = length;
		this.active = active;
		this.isMain = isMain;
		this.createdAt = LocalDateTime.now();
		this.updatedAt = LocalDateTime.now();
	}
}
