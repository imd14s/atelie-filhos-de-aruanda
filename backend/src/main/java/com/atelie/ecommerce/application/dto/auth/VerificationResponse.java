package com.atelie.ecommerce.application.dto.auth;
 
/**
 * DTO para resposta de verificação de conta.
 * Segue o padrão de encapsulamento de mensagens simples em objetos JSON.
 */
public record VerificationResponse(
    String message
) {}
