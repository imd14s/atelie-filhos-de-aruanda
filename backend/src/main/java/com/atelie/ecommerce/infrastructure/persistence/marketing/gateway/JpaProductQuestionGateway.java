package com.atelie.ecommerce.infrastructure.persistence.marketing.gateway;


import java.util.UUID;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.marketing.gateway.ProductQuestionGateway;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductQuestionRepository;
import lombok.RequiredArgsConstructor;
@Component
@RequiredArgsConstructor
public class JpaProductQuestionGateway implements ProductQuestionGateway {

    private final JpaProductQuestionRepository questionRepository;

    @Override
    public void deleteByUserId(UUID userId) {
        questionRepository.deleteByUserId(userId);
    }
}
