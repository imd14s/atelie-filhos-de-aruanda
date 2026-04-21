package com.atelie.ecommerce.application.dto.subscription;

import java.util.List;



/**
 * Paginated response for active subscriptions list.
 * Contains pagination metadata and list of users with active subscriptions.
 */
public record ActiveSubscriptionsPageResponse(
    List<ActiveSubscriptionUserResponse> content,
    int pageNumber,
    int pageSize,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last
) {}
