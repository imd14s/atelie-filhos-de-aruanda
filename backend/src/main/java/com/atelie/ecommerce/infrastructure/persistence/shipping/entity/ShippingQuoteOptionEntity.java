package com.atelie.ecommerce.infrastructure.persistence.shipping.entity;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "shipping_quote_options")
public class ShippingQuoteOptionEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "quote_id", nullable = false)
    private UUID quoteId;

    @Column(name = "option_name", length = 100, nullable = false)
    private String optionName;

    @Column(name = "price", nullable = false)
    private BigDecimal price;

    @Column(name = "delivery_time")
    private Integer deliveryTime;

    @Column(name = "free_shipping", nullable = false)
    private boolean freeShipping;

    @Column(name = "provider_code", length = 50)
    private String providerCode;

    public ShippingQuoteOptionEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getQuoteId() { return quoteId; }
    public void setQuoteId(UUID quoteId) { this.quoteId = quoteId; }
    public String getOptionName() { return optionName; }
    public void setOptionName(String optionName) { this.optionName = optionName; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getDeliveryTime() { return deliveryTime; }
    public void setDeliveryTime(Integer deliveryTime) { this.deliveryTime = deliveryTime; }
    public boolean isFreeShipping() { return freeShipping; }
    public void setFreeShipping(boolean freeShipping) { this.freeShipping = freeShipping; }
    public String getProviderCode() { return providerCode; }
    public void setProviderCode(String providerCode) { this.providerCode = providerCode; }
}
