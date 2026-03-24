package com.atelie.ecommerce.api.analytics.dto;

import java.util.List;
import java.util.Map;

/**
 * DTO para métricas demográficas de usuários.
 */
public record DemographicMetricsResponse(
        long loggedUsers,
        long guestUsers,
        Map<String, Long> devices,   // MOBILE, DESKTOP, etc
        Map<String, Long> locations, // Estado ou Cidade
        Map<String, Long> ageGroups, // 18-24, 25-34, etc
        Map<String, Long> genderGroups // Masculino, Feminino, etc
) {}
