package com.atelie.ecommerce.domain.blog.model;

import java.time.LocalDateTime;
import java.util.UUID;

/** Entidade de domínio para Artigos do Blog. */
public class BlogPost {
    private UUID id;
    private String name;
    private String slug; // URL-friendly identifier
    private String content; // Rich Text
    private String coverImageUrl; // Cover image URL (uploaded)
    private String videoUrl; // YouTube
    private UUID categoryId;
    private UUID productId; // Main Product (Optional)
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BlogPost() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getTitle() { return getName(); }
    public void setTitle(String title) { setName(title); }

    public static BlogPostBuilder builder() { return new BlogPostBuilder(); }

    public static class BlogPostBuilder {
        private UUID id;
        private String name;
        private String slug;
        private String content;
        private String coverImageUrl;
        private String videoUrl;
        private UUID categoryId;
        private UUID productId;
        private Boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public BlogPostBuilder id(UUID id) { this.id = id; return this; }
        public BlogPostBuilder name(String name) { this.name = name; return this; }
        public BlogPostBuilder title(String title) { this.name = title; return this; }
        public BlogPostBuilder slug(String slug) { this.slug = slug; return this; }
        public BlogPostBuilder content(String content) { this.content = content; return this; }
        public BlogPostBuilder coverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; return this; }
        public BlogPostBuilder videoUrl(String videoUrl) { this.videoUrl = videoUrl; return this; }
        public BlogPostBuilder categoryId(UUID categoryId) { this.categoryId = categoryId; return this; }
        public BlogPostBuilder productId(UUID productId) { this.productId = productId; return this; }
        public BlogPostBuilder active(Boolean active) { this.active = active; return this; }
        public BlogPostBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public BlogPostBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public BlogPost build() {
            BlogPost post = new BlogPost();
            post.setId(id);
            post.setName(name);
            post.setSlug(slug);
            post.setContent(content);
            post.setCoverImageUrl(coverImageUrl);
            post.setVideoUrl(videoUrl);
            post.setCategoryId(categoryId);
            post.setProductId(productId);
            post.setActive(active);
            post.setCreatedAt(createdAt);
            post.setUpdatedAt(updatedAt);
            return post;
        }
    }
}
