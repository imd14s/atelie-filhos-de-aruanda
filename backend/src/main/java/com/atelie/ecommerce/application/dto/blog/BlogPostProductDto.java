package com.atelie.ecommerce.application.dto.blog;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;




/**
 * DTO para vinculação entre Posts do Blog e Produtos da Loja.
 * Contém informações básicas do produto para exibição em carrossel no frontend.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogPostProductDto {
    private UUID productId;
    private Integer position;
    
    // Enriched fields for the storefront (carousel)
    private String name;
    private BigDecimal price;
    private String imageUrl;
}
