package com.atelie.ecommerce.domain.blog.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidade de domínio para Artigos do Blog.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogPost {
    private UUID id;
    private String title;
    private String slug; // URL-friendly identifier

    private String content; // Rich Text
    private String coverImageUrl; // Cover image URL (uploaded)
    private String videoUrl; // YouTube
    private UUID categoryId;
    private UUID productId; // Main Product (Optional)
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}
