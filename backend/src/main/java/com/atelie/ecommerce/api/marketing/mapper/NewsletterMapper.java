package com.atelie.ecommerce.api.marketing.mapper;

import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.dto.marketing.NewsletterSubscriberResponse;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;

/**
 * Mapper para conversão entre entidades de Newsletter entity DTOs.
 * Garante o isolamento do domínio do Ateliê entity a consistência dos contratos de API.
 */
@Component
public class NewsletterMapper {

    public NewsletterSubscriberResponse toResponse(NewsletterSubscriber subscriber) {
        if (subscriber == null) return null;

        return NewsletterSubscriberResponse.builder()
                .id(subscriber.getId())
                .email(subscriber.getEmail())
                .verified(Boolean.TRUE.equals(subscriber.getEmailVerified()))
                .subscribedAt(subscriber.getSubscribedAt())
                .build();
    }
}
