package com.atelie.ecommerce.infrastructure.persistence.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "product_variants", indexes = {
		@Index(name = "idx_variants_product", columnList = "product_id"),
		@Index(name = "idx_variants_active", columnList = "active")})
public class ProductVariantEntity {

	public ProductVariantEntity() {}

	public static ProductVariantEntityBuilder builder() { return new ProductVariantEntityBuilder(); }

	public static class ProductVariantEntityBuilder {
		private UUID id;
		private ProductEntity product;
		private String sku;
		private String gtin;
		private String slug;
		private BigDecimal price;
		private BigDecimal originalPrice;
		private Integer stock;
		private String title;
		private String description;
		private BigDecimal weight;
		private BigDecimal height;
		private BigDecimal width;
		private BigDecimal length;
		private BigDecimal lastNotifiedPrice;
		private String color;
		private String size;
		private Boolean isMain = false;
		private Boolean active = true;
		private Set<ProductMediaEntity> media = new LinkedHashSet<>();

		public ProductVariantEntityBuilder id(UUID id) { this.id = id; return this; }
		public ProductVariantEntityBuilder product(ProductEntity product) { this.product = product; return this; }
		public ProductVariantEntityBuilder sku(String sku) { this.sku = sku; return this; }
		public ProductVariantEntityBuilder gtin(String gtin) { this.gtin = gtin; return this; }
		public ProductVariantEntityBuilder slug(String slug) { this.slug = slug; return this; }
		public ProductVariantEntityBuilder price(BigDecimal price) { this.price = price; return this; }
		public ProductVariantEntityBuilder originalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return this; }
		public ProductVariantEntityBuilder stock(Integer stock) { this.stock = stock; return this; }
		public ProductVariantEntityBuilder title(String title) { this.title = title; return this; }
		public ProductVariantEntityBuilder description(String description) { this.description = description; return this; }
		public ProductVariantEntityBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
		public ProductVariantEntityBuilder height(BigDecimal height) { this.height = height; return this; }
		public ProductVariantEntityBuilder width(BigDecimal width) { this.width = width; return this; }
		public ProductVariantEntityBuilder length(BigDecimal length) { this.length = length; return this; }
		public ProductVariantEntityBuilder lastNotifiedPrice(BigDecimal lastNotifiedPrice) { this.lastNotifiedPrice = lastNotifiedPrice; return this; }
		public ProductVariantEntityBuilder color(String color) { this.color = color; return this; }
		public ProductVariantEntityBuilder size(String size) { this.size = size; return this; }
		public ProductVariantEntityBuilder isMain(Boolean isMain) { this.isMain = isMain; return this; }
		public ProductVariantEntityBuilder active(Boolean active) { this.active = active; return this; }
		public ProductVariantEntityBuilder media(Set<ProductMediaEntity> media) { this.media = media; return this; }

		public ProductVariantEntity build() {
			ProductVariantEntity entity = new ProductVariantEntity();
			entity.setId(id); entity.setProduct(product); entity.setSku(sku);
			entity.setGtin(gtin); entity.setSlug(slug); entity.setPrice(price); entity.setOriginalPrice(originalPrice);
			entity.setStock(stock); entity.setTitle(title); entity.setDescription(description);
			entity.setWeight(weight); entity.setHeight(height); entity.setWidth(width);
			entity.setLength(length); entity.setLastNotifiedPrice(lastNotifiedPrice);
			entity.setColor(color); entity.setSize(size); entity.setIsMain(isMain);
			entity.setActive(active); entity.setMedia(media);
			return entity;
		}
	}


	@Id
	@Column(name = "id")
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id", nullable = false)
	@JsonIgnore
	private ProductEntity product;

	@Column(name = "sku", nullable = false, unique = true)
	private String sku;

	@Column(name = "gtin")
	private String gtin;

	@Column(name = "ncm", length = 8)
	private String ncmCode;

	@Column(name = "slug", unique = true)
	private String slug;

	private BigDecimal price;

	@Column(name = "original_price")
	private BigDecimal originalPrice;

@Column(name = "stock", nullable = false)
private Integer stock;

@JsonProperty("title")
@Column(name = "title")
private String title;

@Column(name = "description", columnDefinition = "TEXT")
private String description;

	private BigDecimal weight;
	private BigDecimal height;
	private BigDecimal width;
	private BigDecimal length;
	private BigDecimal lastNotifiedPrice;

@Column(name = "color")
private String color;

@Column(name = "size")
private String size;

	@Column(name = "is_main", nullable = false)
	private Boolean isMain = false;

	@Column(nullable = false)
	private Boolean active = true;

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
		// SKU primário é gerado pelo ProductService.prepareVariants (formato
		// "SKU-{prefixoProductId}-{index}"). O fallback abaixo é defesa-em-
		// profundidade para code paths que persistem ProductVariantEntity
		// direto (testes de Specification/Repository, OrderController, etc.).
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
        return media.stream().map(ProductMediaEntity::getUrl)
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

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public ProductEntity getProduct() { return product; }
	public void setProduct(ProductEntity product) { this.product = product; }
	public String getSku() { return sku; }
	public void setSku(String sku) { this.sku = sku; }
	public String getGtin() { return gtin; }
	public void setGtin(String gtin) { this.gtin = gtin; }
	/** @return NCM lembrado para emissão de NF-e (pode ser nulo) */
	public String getNcmCode() { return ncmCode; }
	/** @param ncmCode NCM com 8 dígitos lembrado para emissão de NF-e */
	public void setNcmCode(String ncmCode) { this.ncmCode = ncmCode; }
	public String getSlug() { return slug; }
	public void setSlug(String slug) { this.slug = slug; }
	public BigDecimal getPrice() { return price; }
	public void setPrice(BigDecimal price) { this.price = price; }
	public BigDecimal getOriginalPrice() { return originalPrice; }
	public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
	public Integer getStock() { return stock; }
	public void setStock(Integer stock) { this.stock = stock; }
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
	public Boolean getIsMain() { return isMain; }
	public void setIsMain(Boolean isMain) { this.isMain = isMain; }
public Boolean getActive() { return active; }
public void setActive(Boolean active) { this.active = active; }
public Set<ProductMediaEntity> getMedia() { return media; }
public void setMedia(Set<ProductMediaEntity> media) { this.media = media; }
public LocalDateTime getCreatedAt() { return createdAt; }
public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
public LocalDateTime getUpdatedAt() { return updatedAt; }
public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
public String getColor() { return color; }
public void setColor(String color) { this.color = color; }
public String getSize() { return size; }
public void setSize(String size) { this.size = size; }
}
