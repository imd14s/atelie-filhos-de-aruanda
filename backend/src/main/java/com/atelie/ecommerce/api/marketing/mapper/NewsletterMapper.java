package com.atelie.ecommerce.api.marketing.mapper;
import com.atelie.ecommerce.application.dto.marketing.NewsletterSubscriberResponse;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import org.springframework.stereotype.Component;




/**
 * Mapper para conversão entre entidades de Newsletter e DTOs.
 * Garante o isolamento do domínio do Ateliê e a consistência dos contratos de API.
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
