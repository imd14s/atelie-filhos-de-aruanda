package com.atelie.ecommerce.application.dto.catalog.category;


import java.util.UUID;
public class CategoryResponse {

    private UUID categoryId;
    private String name;
    private Boolean active;

    public CategoryResponse(UUID categoryId, String name, Boolean active) {
        this.categoryId = categoryId;
        this.name = name;
        this.active = active;
    }

    public UUID getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public Boolean getActive() { return active; }
}
