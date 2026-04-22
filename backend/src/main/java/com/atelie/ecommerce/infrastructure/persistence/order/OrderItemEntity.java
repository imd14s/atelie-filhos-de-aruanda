package com.atelie.ecommerce.infrastructure.persistence.order;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "order_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemEntity {

    @Id
    @Column(name = "id")
    private UUID itemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private OrderEntity order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariantEntity variant;

    @Column(name = "product_name")
    private String productName;

    @Column(name = "product_sku")
    private String productSku;

    @Column(name = "product_image_url")
    private String productImageUrl;

    private Integer quantity;

    @Column(name = "unit_price")
    private BigDecimal unitPrice;

    @Column(name = "total_price")
    private BigDecimal totalPrice;

    private BigDecimal discount;

    // Compatibility getters/setters
    public UUID getId() {
        return itemId;
    }

    public void setId(UUID itemId) {
        this.itemId = itemId;
    }

    public String getSku() {
        return productSku;
    }

    public void setSku(String productSku) {
        this.productSku = productSku;
    }
}
