package com.atelie.ecommerce.domain.blog.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Entidade para vinculação entre Posts do Blog e Produtos da Loja.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogPostProduct {
    private UUID id;
    private UUID postId;
    private UUID productId;
    private Integer position;
}
