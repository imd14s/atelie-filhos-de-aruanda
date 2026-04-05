package com.atelie.ecommerce.domain.catalog.category.dto;

public record CreateCategoryRequest(
    String name,
    Boolean active
) {}