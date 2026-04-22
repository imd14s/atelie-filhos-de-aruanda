package com.atelie.ecommerce.application.dto.blog;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCommentResponse {

@JsonProperty("id")
private UUID identifier;
	private UUID postId;
	private String postTitle;
	private String postSlug;
	private UUID userId;
	private String userName; // To display who made the comment
	private String userPhotoUrl;
	private String content;
	private String status;
	private LocalDateTime createdAt;
	private String reply;
	private LocalDateTime repliedAt;
}
