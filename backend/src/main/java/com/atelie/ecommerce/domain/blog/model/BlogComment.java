package com.atelie.ecommerce.domain.blog.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidade de domínio para Comentários de Posts do Blog.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogComment {
    private UUID id;
    private UUID postId;
    private UUID userId;
    private String content;
    private String status; // PENDING, APPROVED, REJECTED
    private LocalDateTime createdAt;
    private String reply;
    private LocalDateTime repliedAt;
}
