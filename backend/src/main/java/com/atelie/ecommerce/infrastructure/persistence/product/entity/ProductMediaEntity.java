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
    private UUID mediaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    @JsonIgnore
    private ProductVariantEntity variant;

    @Column(nullable = false, length = 512)
    private String mediaUrl;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String mediaType = "IMAGE"; // IMAGE, VIDEO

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
        this.createdAt = LocalDateTime.now();
        if (this.isCover == null)
            this.isCover = false;
        if (this.sortOrder == null)
            this.sortOrder = 0;
        if (this.mediaType == null)
            this.mediaType = "IMAGE";
    }

    // Compatibility getters/setters
    public UUID getId() {
        return mediaId;
    }

    public void setId(UUID mediaId) {
        this.mediaId = mediaId;
    }

    public String getUrl() {
        return mediaUrl;
    }

    public void setUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }

    public String getType() {
        return mediaType;
    }

    public void setType(String mediaType) {
        this.mediaType = mediaType;
    }
}
