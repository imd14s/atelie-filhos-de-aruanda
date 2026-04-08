package com.atelie.ecommerce.domain.analytics.model;

import java.util.List;
import java.util.Map;

public record DemographicMetricsResponse(
        long loggedUsers,
        long guestUsers,
        Map<String, Long> devices,
        Map<String, Long> locations,
        Map<String, Long> ageGroups,
        Map<String, Long> genderGroups
) {
    public record MetricEntry(String label, long value) {}
}