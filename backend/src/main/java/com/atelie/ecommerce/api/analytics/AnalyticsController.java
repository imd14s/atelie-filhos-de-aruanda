package com.atelie.ecommerce.api.analytics;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.application.dto.analytics.AnalyticsEventRequest;
import com.atelie.ecommerce.application.service.analytics.AnalyticsService;
import com.atelie.ecommerce.domain.analytics.model.CustomerProfileResponse;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.DemographicMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.FunnelMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.PerformanceMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.ProductPerformanceResponse;
import com.atelie.ecommerce.domain.analytics.model.RetentionMetricsResponse;




@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DashboardMetricsResponse> getDashboardMetrics(
            @RequestParam(required = false, defaultValue = "30d") String period) {
        return ResponseEntity.ok(analyticsService.getDashboardMetrics(period));
    }

    @GetMapping("/funnel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FunnelMetricsResponse> getFunnelMetrics(
            @RequestParam(required = false, defaultValue = "30d") String period) {
        return ResponseEntity.ok(analyticsService.getFunnelMetrics(period));
    }

    @GetMapping("/retention")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RetentionMetricsResponse> getRetentionMetrics() {
        return ResponseEntity.ok(analyticsService.getRetentionMetrics());
    }

    @GetMapping("/customer-profile")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CustomerProfileResponse> getCustomerProfile(
            @RequestParam String query) {
        CustomerProfileResponse profile = analyticsService.getCustomerProfile(query);
        if (profile == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(profile);
    }

    @GetMapping("/performance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PerformanceMetricsResponse> getPerformanceMetrics() {
        return ResponseEntity.ok(analyticsService.getPerformanceMetrics());
    }

    @GetMapping("/product-performance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ProductPerformanceResponse>> getProductPerformance(
            @RequestParam(required = false, defaultValue = "30d") String period) {
        return ResponseEntity.ok(analyticsService.getProductPerformanceMetrics(period));
    }

    @GetMapping("/demographics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemographicMetricsResponse> getDemographicMetrics() {
        return ResponseEntity.ok(analyticsService.getDemographicMetrics());
    }

    @PostMapping("/events")
    public ResponseEntity<Void> recordEvent(@Valid @RequestBody AnalyticsEventRequest request) {
        analyticsService.recordEvent(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
