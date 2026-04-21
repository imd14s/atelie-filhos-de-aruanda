package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;




/**
 * DTO para resposta de assinante da newsletter.
 * Evita a exposição direta da entidade NewsletterSubscriber para o dashboard do Ateliê.
 */
@Getter
@Builder
public class NewsletterSubscriberResponse {
    private UUID id;
    private String email;
    private boolean verified;
    private LocalDateTime subscribedAt;
    private LocalDateTime verifiedAt;
}
