package com.atelie.ecommerce.application.dto.marketing;

/**
 * Result of a test send.
 *
 * @param recipient address that received the test (always the authenticated user)
 * @param subject   subject sent (with "[TESTE]" prefix)
 */
public record EmailTestSendResponse(String recipient, String subject) {}
