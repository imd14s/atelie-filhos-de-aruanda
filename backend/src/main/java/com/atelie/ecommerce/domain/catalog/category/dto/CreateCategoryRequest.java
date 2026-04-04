package com.atelie.ecommerce.domain.catalog.category.dto;

public record CreateCategoryRequest(
    String name,
    Boolean active
) {
    public static CreateCategoryRequest fromApiRequest(com.atelie.ecommerce.api.catalog.category.dto.CreateCategoryRequest api) {
        return new CreateCategoryRequest(api.getName(), api.getActive());
    }
}