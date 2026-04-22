package com.atelie.ecommerce.application.dto.blog;

import java.time.LocalDateTime;
import java.util.List;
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
public class BlogPostResponse {

@JsonProperty("id")
private UUID identifier;
	private String title;
	private String slug;
	private String content; // Rich Text
	private String coverImageUrl; // Cover image URL
	private String videoUrl; // YouTube
	private UUID categoryId;
	private UUID productId; // Main Product (Optional)
	private Boolean active;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	// Lista de produtos vinculados (será preenchida pelo controller/mapper)
	private List<BlogPostProductDto> products;
}
