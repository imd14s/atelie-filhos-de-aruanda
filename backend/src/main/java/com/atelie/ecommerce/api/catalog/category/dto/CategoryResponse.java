package com.atelie.ecommerce.api.catalog.category.dto;

import java.util.UUID;

public class CategoryResponse {

    private UUID id;
    private String name;
    private String slug;
    private Boolean active;

    public CategoryResponse(UUID id, String name, String slug, Boolean active) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.active = active;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public Boolean getActive() { return active; }
}
