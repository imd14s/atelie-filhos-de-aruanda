package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;



/**
 * DTO padronizado para respostas de operações de Newsletter.
 * Substitui o uso de Map genérico para garantir tipagem forte e consistência na API.
 */
public record NewsletterMessageResponse(
    String message,
    String email,
    LocalDateTime timestamp
) {
    public static NewsletterMessageResponse ofEntity(String message, String email) {
        return new NewsletterMessageResponse(message, email, LocalDateTime.now());
    }

    public static NewsletterMessageResponse ofEntity(String message) {
        return new NewsletterMessageResponse(message, null, LocalDateTime.now());
    }
}
