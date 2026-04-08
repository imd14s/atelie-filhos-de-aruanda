package com.atelie.ecommerce.api.catalog.mapper;

import com.atelie.ecommerce.application.dto.catalog.ReviewResponse;
import com.atelie.ecommerce.domain.catalog.model.Review;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ReviewMapperDDTTest {

    private final ReviewMapper mapper = new ReviewMapper();

    @Nested
    @DisplayName("Review -> ReviewResponse Mapping - DDT")
    class ToResponseMapping {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideReviewScenarios")
        void toResponse_Scenarios(ReviewMapperScenario scenario) {
            ReviewResponse response = mapper.toResponse(scenario.review(), scenario.productName(), scenario.productImage());

            if (scenario.review() == null) {
                assertNull(response);
            } else {
                assertNotNull(response);
                assertEquals(scenario.review().getId(), response.getId());
                assertEquals(scenario.productName(), response.getProductName());
                assertEquals(scenario.productImage(), response.getProductImage());
                assertEquals(scenario.review().getRating(), response.getRating());
                assertEquals(scenario.review().getComment(), response.getComment());
                assertEquals(scenario.review().isApproved(), response.isApproved());
            }
        }

        static Stream<ReviewMapperScenario> provideReviewScenarios() {
            UUID reviewId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            Review fullReview = Review.builder()
                    .id(reviewId)
                    .productId(productId)
                    .userId(userId)
                    .userName("John Doe")
                    .rating(5)
                    .comment("Excellent product!")
                    .mediaUrls(List.of("url1", "url2"))
                    .createdAt(now)
                    .approved(true)
                    .reply("Thank you!")
                    .userPhotoUrl("photo_url")
                    .build();

            Review minimalReview = Review.builder()
                    .id(reviewId)
                    .rating(1)
                    .approved(false)
                    .build();

            return Stream.of(
                new ReviewMapperScenario("T01: [CF] Mapeamento completo", fullReview, "Caneca Aruanda", "image.png"),
                new ReviewMapperScenario("T02: [CF] Mapeamento com review mínimo", minimalReview, "Camiseta", null),
                new ReviewMapperScenario("T03: [BC] Review nulo retorna nulo", null, "X", "Y")
            );
        }
    }

    record ReviewMapperScenario(String description, Review review, String productName, String productImage) {}
}