package com.atelie.ecommerce.application.dto.catalog.product;

import com.atelie.ecommerce.application.dto.admin.ServiceProviderResponse;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import com.fasterxml.jackson.annotation.JsonProperty;

@Getter
@Setter
@Builder
@Relation(collectionRelation = "items")
public class ProductResponse extends RepresentationModel<ProductResponse> {
    private UUID id;

    @JsonProperty("title")
    private String name;

    private String description;

    private BigDecimal price;
    private BigDecimal originalPrice;
    private BigDecimal lastNotifiedPrice;

    @JsonProperty("stock")
    private Integer stockQuantity;

    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    private String imageUrl;

    @JsonProperty("discountPercentage")
    private Integer discountPercentage;

    @JsonProperty("category")
    private UUID categoryId;
    private List<String> images;
    private List<ProductMediaResponse> media;
    private List<ProductVariantResponse> variants;
    private Boolean active;
    private Boolean alertEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UUID parentVariantId;
}
