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
@Table(name = "blog_posts")
public class BlogPostEntity {
	@Id
	@Column(name = "id")
	private UUID id;

	@Column(nullable = false)
	private String title;

	@Column(unique = true, length = 200)
	private String slug;

	@Column(columnDefinition = "TEXT", nullable = false)
	private String content;

	@Column(name = "cover_image_url", length = 500)
	private String coverImageUrl;

	@Column(name = "video_url")
	private String videoUrl;

	@Column(name = "category_id", nullable = false)
	private UUID categoryId;

	@Column(name = "product_id")
	private UUID productId;

	private Boolean active;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	public BlogPostEntity() {
	}

	public BlogPostEntity(UUID id, String title, String slug, String content, String coverImageUrl, String videoUrl,
			UUID categoryId, UUID productId, Boolean active, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.title = title;
		this.slug = slug;
		this.content = content;
		this.coverImageUrl = coverImageUrl;
		this.videoUrl = videoUrl;
		this.categoryId = categoryId;
		this.productId = productId;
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

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getCoverImageUrl() {
		return coverImageUrl;
	}

	public void setCoverImageUrl(String coverImageUrl) {
		this.coverImageUrl = coverImageUrl;
	}

	public String getVideoUrl() {
		return videoUrl;
	}

	public void setVideoUrl(String videoUrl) {
		this.videoUrl = videoUrl;
	}

	public UUID getCategoryId() {
		return categoryId;
	}

	public void setCategoryId(UUID categoryId) {
		this.categoryId = categoryId;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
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

	public static BlogPostEntityBuilder builder() {
		return new BlogPostEntityBuilder();
	}

	public static class BlogPostEntityBuilder {
		private UUID id;
		private String title;
		private String slug;
		private String content;
		private String coverImageUrl;
		private String videoUrl;
		private UUID categoryId;
		private UUID productId;
		private Boolean active;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public BlogPostEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public BlogPostEntityBuilder title(String title) {
			this.title = title;
			return this;
		}

		public BlogPostEntityBuilder name(String name) {
			this.title = name;
			return this;
		}

		public BlogPostEntityBuilder slug(String slug) {
			this.slug = slug;
			return this;
		}

		public BlogPostEntityBuilder content(String content) {
			this.content = content;
			return this;
		}

		public BlogPostEntityBuilder coverImageUrl(String coverImageUrl) {
			this.coverImageUrl = coverImageUrl;
			return this;
		}

		public BlogPostEntityBuilder videoUrl(String videoUrl) {
			this.videoUrl = videoUrl;
			return this;
		}

		public BlogPostEntityBuilder categoryId(UUID categoryId) {
			this.categoryId = categoryId;
			return this;
		}

		public BlogPostEntityBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public BlogPostEntityBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public BlogPostEntityBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public BlogPostEntityBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public BlogPostEntity build() {
			return new BlogPostEntity(id, title, slug, content, coverImageUrl, videoUrl, categoryId, productId, active,
					createdAt, updatedAt);
		}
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
}
