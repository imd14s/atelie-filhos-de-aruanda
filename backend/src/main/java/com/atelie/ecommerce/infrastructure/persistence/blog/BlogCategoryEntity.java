package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "blog_categories")
public class BlogCategoryEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(nullable = false)
    private String title;

    @Column(name = "slug", nullable = false, unique = true)
    private String slug;

    @Column(name = "parent_id")
    private UUID parentId;

    private Boolean active;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public BlogCategoryEntity() {
    }

    public BlogCategoryEntity(UUID id, String title, String slug, UUID parentId, Boolean active, LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.title = title;
        this.slug = slug;
        this.parentId = parentId;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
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
        return title;
    }

    public void setName(String name) {
        this.title = name;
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

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
        if (createdAt == null)
            createdAt = LocalDateTime.now();
        if (updatedAt == null)
            updatedAt = LocalDateTime.now();
        if (active == null)
            active = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public static BlogCategoryEntityBuilder builder() {
        return new BlogCategoryEntityBuilder();
    }

    public static class BlogCategoryEntityBuilder {
        private UUID id;
        private String title;
        private String slug;
        private UUID parentId;
        private Boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public BlogCategoryEntityBuilder id(UUID id) {
            this.id = id;
            return this;
        }

        public BlogCategoryEntityBuilder title(String title) {
            this.title = title;
            return this;
        }

        public BlogCategoryEntityBuilder name(String name) {
            this.title = name;
            return this;
        }

        public BlogCategoryEntityBuilder slug(String slug) {
            this.slug = slug;
            return this;
        }

        public BlogCategoryEntityBuilder parentId(UUID parentId) {
            this.parentId = parentId;
            return this;
        }

        public BlogCategoryEntityBuilder active(Boolean active) {
            this.active = active;
            return this;
        }

        public BlogCategoryEntityBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public BlogCategoryEntityBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public BlogCategoryEntity build() {
            return new BlogCategoryEntity(id, title, slug, parentId, active, createdAt, updatedAt);
        }
    }
}
