package com.atelie.ecommerce.domain.catalog.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Category {
	private UUID id;
	private String name;
	private String slug;
	private Boolean active;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

    public Category() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getTitle() { return getName(); }
	public void setTitle(String title) { setName(title); }
	public String getSlug() { return slug; }
	public void setSlug(String slug) { this.slug = slug; }
	public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static CategoryBuilder builder() { return new CategoryBuilder(); }

    public static class CategoryBuilder {
        private UUID id; private String name; private String slug; private Boolean active; private LocalDateTime createdAt; private LocalDateTime updatedAt;

        public CategoryBuilder id(UUID id) { this.id = id; return this; }
		public CategoryBuilder name(String name) { this.name = name; return this; }
		public CategoryBuilder title(String title) { this.name = title; return this; }
		public CategoryBuilder slug(String slug) { this.slug = slug; return this; }
		public CategoryBuilder active(Boolean active) { this.active = active; return this; }
        public CategoryBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public CategoryBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public Category build() {
            Category category = new Category();
            category.setId(id);
            category.setName(name);
            category.setSlug(slug);
            category.setActive(active);
            category.setCreatedAt(createdAt);
            category.setUpdatedAt(updatedAt);
            return category;
        }
    }

 	public static Category create(UUID identifier, String name, Boolean active) {
 		return Category.builder().id(identifier).name(name).active(active).build();
 	}
}
