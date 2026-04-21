package com.atelie.ecommerce.application.dto.subscription;

import java.util.UUID;



/**
 * Response DTO for listing users with active subscriptions.
 * Contains user basic info plus subscription details.
 */
public record ActiveSubscriptionUserResponse(
    UUID subscriptionId,
    String userName,
    String userEmail,
    String userDocument,
    String userCellphone,
    String planName,
    String frequency,
    String status,
    UserAddressResponse address
) {
    /**
     * Nested record for user address information.
     */
    public record UserAddressResponse(
        String street,
        String number,
        String complement,
        String neighborhood,
        String city,
        String state,
        String zipCode
    ) {}
}
