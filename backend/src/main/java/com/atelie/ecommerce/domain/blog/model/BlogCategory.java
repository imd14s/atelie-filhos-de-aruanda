package com.atelie.ecommerce.domain.blog.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidade de domínio para Categorias do Blog. Suporta hierarquia de até 2
 * níveis.
 */
public class BlogCategory {
    private UUID id;
    private String name;
    private UUID parentId;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BlogCategory() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public UUID getParentId() { return parentId; }
    public void setParentId(UUID parentId) { this.parentId = parentId; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getTitle() { return getName(); }
    public void setTitle(String title) { setName(title); }

    public static BlogCategoryBuilder builder() { return new BlogCategoryBuilder(); }

    public static class BlogCategoryBuilder {
        private UUID id;
        private String name;
        private UUID parentId;
        private Boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public BlogCategoryBuilder id(UUID id) { this.id = id; return this; }
        public BlogCategoryBuilder name(String name) { this.name = name; return this; }
        public BlogCategoryBuilder title(String title) { this.name = title; return this; }
        public BlogCategoryBuilder parentId(UUID parentId) { this.parentId = parentId; return this; }
        public BlogCategoryBuilder active(Boolean active) { this.active = active; return this; }
        public BlogCategoryBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public BlogCategoryBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public BlogCategory build() {
            BlogCategory category = new BlogCategory();
            category.setId(id);
            category.setName(name);
            category.setParentId(parentId);
            category.setActive(active);
            category.setCreatedAt(createdAt);
            category.setUpdatedAt(updatedAt);
            return category;
        }
    }
}
