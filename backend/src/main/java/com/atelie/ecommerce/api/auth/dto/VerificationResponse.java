package com.atelie.ecommerce.api.auth.dto;
 
/**
 * DTO para resposta de verificação de conta.
 * Segue o padrão de encapsulamento de mensagens simples em objetos JSON.
 */
public record VerificationResponse(
    String message
) {}
