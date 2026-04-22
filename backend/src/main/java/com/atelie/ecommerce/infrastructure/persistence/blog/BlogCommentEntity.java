package com.atelie.ecommerce.infrastructure.persistence.blog;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;

@Entity
@Table(name = "blog_comments")
@Getter
@Setter
public class BlogCommentEntity {

@Id
    @Column(name = "id")
    private UUID commentId;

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
        if (commentId == null)
            commentId = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (status == null)
			status = "PENDING";
	}
}
