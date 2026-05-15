package com.atelie.ecommerce.application.dto.admin;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO for admin creating a review on behalf of a customer.
 *
 * @param productId   required, UUID of the product
 * @param userName    required, buyer display name
 * @param userPhotoUrl optional, buyer photo URL
 * @param rating      required, 1-5
 * @param comment     optional, max 300 chars
 * @param mediaUrls   optional, max 3 image URLs
 */
public record AdminCreateReviewRequest(
    @NotNull UUID productId,
    @NotBlank String userName,
    String userPhotoUrl,
    @NotNull @Min(1) @Max(5) Integer rating,
    @Size(max = 300) String comment,
    @Size(max = 3) List<String> mediaUrls
) {}
