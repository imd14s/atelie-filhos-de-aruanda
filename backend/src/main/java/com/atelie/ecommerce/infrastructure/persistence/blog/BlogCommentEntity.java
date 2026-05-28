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
@Table(name = "blog_comments")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCommentEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "post_id", nullable = false)
	private UUID postId;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(columnDefinition = "TEXT", nullable = false)
	private String content;

	@Column(length = 20)
	private String status; // PENDING, APPROVED, REJECTED

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(columnDefinition = "TEXT")
	private String reply;

	@Column(name = "replied_at")
	private LocalDateTime repliedAt;

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (status == null)
			status = "PENDING";
	}
}
