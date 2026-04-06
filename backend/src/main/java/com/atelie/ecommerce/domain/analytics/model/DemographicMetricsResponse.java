package com.atelie.ecommerce.domain.analytics.model;

import java.util.List;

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
) {
    public record MetricEntry(String label, long value) {}
}