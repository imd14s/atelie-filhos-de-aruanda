package com.atelie.ecommerce.domain.blog.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidade de domínio para Categorias do Blog.
 * Suporta hierarquia de até 2 níveis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCategory {
    private UUID id;
    private String name;

    private UUID parentId;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
