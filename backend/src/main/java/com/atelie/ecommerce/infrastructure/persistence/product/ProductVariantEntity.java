package com.atelie.ecommerce.infrastructure.persistence.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "product_variants", indexes = {@Index(name = "idx_variants_product", columnList = "product_id"),
		@Index(name = "idx_variants_active", columnList = "active")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariantEntity {

    @Id
    @Column(name = "id")
    private UUID variantId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private ProductEntity product;

    @Column(nullable = false, unique = true)
    private String productSku;

    private String productGtin;

    private BigDecimal price;

    @Column(name = "original_price")
    private BigDecimal originalPrice;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    @JsonProperty("title")
    private String variantName;

    @Column(columnDefinition = "TEXT")
    private String variantDescription;

    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;

    private String variantColor;
    private String variantSize;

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
        if (this.variantId == null)
            this.variantId = java.util.UUID.randomUUID();
        if (this.productSku == null || this.productSku.isBlank()) {
            this.productSku = "AUTO-" + java.util.UUID.randomUUID().toString().substring(0, 8);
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
		if (media == null || media.isEmpty())
			return null;

		return media.stream().filter(m -> Boolean.TRUE.equals(m.getIsCover()) && !"VIDEO".equals(m.getType()))
				.map(m -> m.getUrl()).findFirst().orElse(media.stream().filter(m -> "IMAGE".equals(m.getType()))
						.map(m -> m.getUrl()).findFirst().orElse(null));
	}

	public void setImageUrl(String imageUrl) {
	}

	@JsonIgnore
	public Set<String> getImages() {
		if (media == null)
			return new java.util.LinkedHashSet<>();
		return media.stream().filter(m -> "IMAGE".equals(m.getType())).map(m -> m.getUrl())
				.collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
	}

    public ProductVariantEntity(ProductEntity product, String productSku, String variantName, String variantDescription, BigDecimal price,
            Integer stockQuantity, BigDecimal weight, BigDecimal height, BigDecimal width, BigDecimal length, Boolean active,
            Boolean isMain) {
        this.variantId = java.util.UUID.randomUUID();
        this.product = product;
        this.productSku = productSku;
        this.variantName = variantName;
        this.variantDescription = variantDescription;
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

    public ProductVariantEntity(ProductEntity product, String productSku, String productGtin, BigDecimal price, Integer stockQuantity,
            String variantColor, String variantSize, boolean active) {
        this(product, productSku, null, null, price, stockQuantity, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                active, true);
        this.productGtin = productGtin;
        this.variantColor = variantColor;
        this.variantSize = variantSize;
    }

    public ProductVariantEntity(ProductEntity product, String productSku, String productGtin, BigDecimal price, Integer stockQuantity,
            String variantColor, boolean active) {
        this(product, productSku, productGtin, price, stockQuantity, variantColor, null, active);
    }

    public ProductVariantEntity(ProductEntity product, String productSku, String variantName, String variantDescription, BigDecimal price,
            Integer stockQuantity, boolean isMain) {
        this(product, productSku, variantName, variantDescription, price, stockQuantity, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, true, isMain);
    }

    public ProductVariantEntity(ProductEntity product, String productSku, String variantName, String variantDescription, int price,
            String attributes, boolean active) {
        this(product, productSku, variantName, variantDescription, BigDecimal.valueOf(price), 0, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, active, false);
    }

    // Compatibility getters/setters
    public UUID getId() {
        return variantId;
    }

    public void setId(UUID variantId) {
        this.variantId = variantId;
    }

    public String getSku() {
        return productSku;
    }

    public void setSku(String productSku) {
        this.productSku = productSku;
    }

    public String getGtin() {
        return productGtin;
    }

    public void setGtin(String productGtin) {
        this.productGtin = productGtin;
    }

    public String getName() {
        return variantName;
    }

    public void setName(String variantName) {
        this.variantName = variantName;
    }

    public String getDescription() {
        return variantDescription;
    }

    public void setDescription(String variantDescription) {
        this.variantDescription = variantDescription;
    }

    public Integer getStock() {
        return stockQuantity;
    }

    public void setStock(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getColor() {
        return variantColor;
    }

    public void setColor(String variantColor) {
        this.variantColor = variantColor;
    }

    public String getSize() {
        return variantSize;
    }

    public void setSize(String variantSize) {
        this.variantSize = variantSize;
    }
}
