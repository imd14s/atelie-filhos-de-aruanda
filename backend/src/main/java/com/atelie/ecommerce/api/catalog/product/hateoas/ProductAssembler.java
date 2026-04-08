package com.atelie.ecommerce.api.catalog.product.hateoas;

import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ProductAssembler implements RepresentationModelAssembler<ProductResponse, ProductResponse> {

    @Override
    public ProductResponse toModel(ProductResponse entity) {
        entity.add(Link.of("/api/products/" + entity.getId()).withSelfRel());
        entity.add(Link.of("/api/products").withRel("products"));
        entity.add(Link.of("/api/products/images").withRel("upload-image"));

        if (entity.getVariants() != null && !entity.getVariants().isEmpty()) {
            entity.add(Link.of("/api/products/" + entity.getId() + "/variants").withRel("variants"));
        }

        return entity;
    }
}