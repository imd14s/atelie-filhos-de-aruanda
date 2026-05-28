package com.atelie.ecommerce.domain.blog.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidade de domínio para Categorias do Blog. Suporta hierarquia de até 2
 * níveis.
 */
public class BlogCategory {
    private UUID id;
    private String title;
    private String slug;
    private UUID parentId;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BlogCategory() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getName() {
        return getTitle();
    }

    public void setName(String name) {
        setTitle(name);
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public UUID getParentId() {
        return parentId;
    }

    public void setParentId(UUID parentId) {
        this.parentId = parentId;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public static BlogCategoryBuilder builder() {
        return new BlogCategoryBuilder();
    }

    public static class BlogCategoryBuilder {
        private UUID id;
        private String title;
        private String slug;
        private UUID parentId;
        private Boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public BlogCategoryBuilder id(UUID id) {
            this.id = id;
            return this;
        }

        public BlogCategoryBuilder title(String title) {
            this.title = title;
            return this;
        }

        public BlogCategoryBuilder name(String name) {
            this.title = name;
            return this;
        }

        public BlogCategoryBuilder slug(String slug) {
            this.slug = slug;
            return this;
        }

        public BlogCategoryBuilder parentId(UUID parentId) {
            this.parentId = parentId;
            return this;
        }

        public BlogCategoryBuilder active(Boolean active) {
            this.active = active;
            return this;
        }

        public BlogCategoryBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public BlogCategoryBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public BlogCategory build() {
            BlogCategory category = new BlogCategory();
            category.setId(id);
            category.setTitle(title);
            category.setSlug(slug != null ? slug : generateSlug(title));
            category.setParentId(parentId);
            category.setActive(active);
            category.setCreatedAt(createdAt);
            category.setUpdatedAt(updatedAt);
            return category;
        }

        private String generateSlug(String title) {
            if (title == null) return "unknown";
            return title.toLowerCase().replaceAll("[^a-z0-9\\s-]", "").trim().replaceAll("\\s+", "-");
        }
    }
}
