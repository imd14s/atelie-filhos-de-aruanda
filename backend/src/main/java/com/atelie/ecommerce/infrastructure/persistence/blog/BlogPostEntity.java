package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "blog_posts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogPostEntity {
	
	public static class BlogPostEntityBuilder {
		public BlogPostEntityBuilder title(String title) {
			this.name = title;
			return this;
		}
	}

	public String getTitle() {
		return getName();
	}

	public void setTitle(String title) {
		setName(title);
	}

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(nullable = false)
	private String name;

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
