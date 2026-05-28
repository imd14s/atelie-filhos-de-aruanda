package com.atelie.ecommerce.infrastructure.persistence.product.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "product_media")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductMediaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    @JsonIgnore
    private ProductVariantEntity variant;

    @Column(nullable = false, length = 512)
    private String url;

    @Builder.Default
    @Column(nullable = false, length = 100)
    private String type = "IMAGE"; // IMAGE, VIDEO

    @Builder.Default
    @Column(name = "is_cover", nullable = false)
    private Boolean isCover = false;

    @Builder.Default
    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        // Garante o ID antes do INSERT — alinha com ProductEntity e
        // ProductVariantEntity, que também geram UUID no @PrePersist em
        // vez de depender do @GeneratedValue(AUTO) com UUID.
        if (this.id == null)
            this.id = UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
        if (this.isCover == null)
            this.isCover = false;
        if (this.sortOrder == null)
            this.sortOrder = 0;
        if (this.type == null)
            this.type = "IMAGE";
    }
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public ProductEntity getProduct() { return product; }
    public void setProduct(ProductEntity product) { this.product = product; }
    public ProductVariantEntity getVariant() { return variant; }
    public void setVariant(ProductVariantEntity variant) { this.variant = variant; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Boolean getIsCover() { return isCover; }
    public void setIsCover(Boolean isCover) { this.isCover = isCover; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
