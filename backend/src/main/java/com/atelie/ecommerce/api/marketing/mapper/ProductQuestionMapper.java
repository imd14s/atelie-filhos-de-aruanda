package com.atelie.ecommerce.api.marketing.mapper;

import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.dto.marketing.ProductQuestionResponse;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;

/**
 * Mapper para conversão entre o modelo de domínio ProductQuestion entity DTOs de resposta.
 */
@Component
public class ProductQuestionMapper {

    /**
     * Converte o modelo de domínio em um DTO de resposta.
     * @param domain O modelo de domínio.
     * @return O DTO correspondente.
     */
    public ProductQuestionResponse toResponse(ProductQuestion domain) {
        if (domain == null) return null;
        
        return new ProductQuestionResponse(
                domain.getId(),
                domain.getProductId(),
                domain.getUserId(),
                domain.getUserName(),
                domain.getQuestion(),
                domain.getAnswer(),
                domain.getStatus(),
                domain.getCreatedAt(),
                domain.getUpdatedAt()
        );
    }
}
