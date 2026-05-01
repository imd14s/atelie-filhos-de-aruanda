package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;

@Entity
@Table(name = "blog_categories")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCategoryEntity {
	
	public static class BlogCategoryEntityBuilder {
		public BlogCategoryEntityBuilder name(String name) {
			this.title = name;
			return this;
		}
	}

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(nullable = false)
	private String title;

	public String getName() { return getTitle(); }
	public void setName(String name) { setTitle(name); }
	
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }

	@Column(name = "parent_id")
	private UUID parentId;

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
