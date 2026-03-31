package com.atelie.ecommerce.domain.blog.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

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
    private String slug;
    private String content; // Rich Text
    private String coverImageUrl; // Cover image URL (uploaded)
    private String videoUrl; // YouTube
    private UUID categoryId;
    private UUID productId; // Main Product (Optional)
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public void setTitle(String title) {
        this.title = title;
        this.slug = generateSlug(title);
    }

    public static String generateSlug(String title) {
        if (title == null) return null;
        return title.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .trim();
    }
}
