package com.atelie.ecommerce.application.dto.catalog.category;

import java.util.UUID;

public class CategoryResponse {

	private UUID categoryId;
	private String name;
	private String slug;
	private Boolean active;

	public CategoryResponse(UUID categoryId, String name, String slug, Boolean active) {
		this.categoryId = categoryId;
		this.name = name;
		this.slug = slug;
		this.active = active;
	}

	public UUID getCategoryId() {
		return categoryId;
	}

	public String getName() {
		return name;
	}

	public String getSlug() {
		return slug;
	}

	public Boolean getActive() {
		return active;
	}
}
