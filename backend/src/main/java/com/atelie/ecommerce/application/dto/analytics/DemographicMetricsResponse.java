package com.atelie.ecommerce.application.dto.analytics;

import java.util.List;

/**
 * DTO para métricas demográficas de usuários.
 */
public record DemographicMetricsResponse(
        long loggedUsers,
        long guestUsers,
        List<MetricEntry> countries,
        List<MetricEntry> states,
        List<MetricEntry> cities,
        List<MetricEntry> devices,
        List<MetricEntry> browsers,
        List<MetricEntry> ageGroups,
        List<MetricEntry> genderGroups
) {}
