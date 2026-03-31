package com.atelie.ecommerce.api.blog.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogPostRequest {
    private String title;
    private String content; // Rich Text
    private String coverImageUrl; // Cover image URL (uploaded via /api/media/upload)
    private String videoUrl; // YouTube
    private UUID categoryId;
    private UUID productId; // Main Product (Optional)
    private Boolean active;
    private List<BlogPostProductDto> products;
}
