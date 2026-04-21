package com.atelie.ecommerce.api.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionsPageResponse;
import com.atelie.ecommerce.application.service.subscription.AdminActiveSubscriptionsService;





/**
 * Controller for admin operations on subscriptions.
 * Provides endpoints for managing and viewing active subscriptions.
 */
@RestController
@RequestMapping("/api/admin/subscriptions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSubscriptionController {

    private final AdminActiveSubscriptionsService adminActiveSubscriptionsService;

    /**
     * Lists all users with active subscriptions.
     * 
     * @param page page number (0-based, default 0)
     * @param size page size (default 20)
     * @return paginated list of users with active subscriptions
     */
    @GetMapping("/active")
    public ResponseEntity<ActiveSubscriptionsPageResponse> getActiveSubscriptions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminActiveSubscriptionsService.getActiveSubscriptions(page, size));
    }
}
