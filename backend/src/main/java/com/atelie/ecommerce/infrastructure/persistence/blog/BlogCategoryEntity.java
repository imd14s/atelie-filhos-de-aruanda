package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;

@Entity
@Table(name = "blog_categories")
@Getter
@Setter
public class BlogCategoryEntity {

@Id
    @Column(name = "id")
    private UUID categoryId;

	@Column(nullable = false)
	private String name;

	@Column(name = "parent_id")
	private UUID parentId;

	private Boolean active;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

@PrePersist
    protected void onCreate() {
        if (categoryId == null)
            categoryId = UUID.randomUUID();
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
