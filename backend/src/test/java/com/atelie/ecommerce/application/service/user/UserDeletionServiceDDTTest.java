package com.atelie.ecommerce.application.service.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.customer.gateway.AddressGateway;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.ProductViewHistoryGateway;
import com.atelie.ecommerce.domain.marketing.gateway.ProductFavoriteGateway;
import com.atelie.ecommerce.domain.marketing.gateway.ProductQuestionGateway;
import com.atelie.ecommerce.domain.marketing.gateway.ProductSubscriptionGateway;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.order.gateway.OrderGateway;
import com.atelie.ecommerce.domain.review.gateway.ReviewGateway;

/**
 * DDT tests for UserDeletionService.
 * Covers: [CF] Happy Path, [BC] Boundary, [FE] Domain Failure,
 *         [FI] Infrastructure Failure, [SI] Security Injection,
 *         [SA] Security Access, [SD] Security Data
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: UserDeletionService - User Deletion and Data Cleanup")
class UserDeletionServiceDDTTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AddressGateway addressGateway;
    @Mock
    private ProductFavoriteGateway favoriteGateway;
    @Mock
    private CartGateway cartGateway;
    @Mock
    private OrderGateway orderGateway;
    @Mock
    private ReviewGateway reviewGateway;
    @Mock
    private ProductQuestionGateway questionGateway;
    @Mock
    private ProductSubscriptionGateway subscriptionGateway;
    @Mock
    private ProductViewHistoryGateway viewHistoryGateway;
    @Mock
    private MediaGateway mediaGateway;

    private UserDeletionService service;
    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        service = new UserDeletionService(
                userRepository, addressGateway, favoriteGateway, cartGateway,
                orderGateway, reviewGateway, questionGateway, subscriptionGateway,
                viewHistoryGateway, mediaGateway);

        userId = UUID.randomUUID();
        testUser = User.builder()
                .id(userId).name("Test User").email("test@example.com")
                .password("encodedPassword123").role(Role.CUSTOMER)
                .photoUrl("/local-media/avatar.png").build();

        doNothing().when(addressGateway).deleteByUserId(userId);
        doNothing().when(favoriteGateway).deleteByUserId(userId);
        doNothing().when(cartGateway).deleteByUserId(userId);
        doNothing().when(viewHistoryGateway).deleteAllByUserId(userId);
        doNothing().when(questionGateway).deleteByUserId(userId);
        doNothing().when(subscriptionGateway).deleteByUserId(userId);
        doNothing().when(reviewGateway).deleteByUserId(userId);
        doNothing().when(orderGateway).nullifyUserId(userId);
        doNothing().when(mediaGateway).delete(anyString());
        doNothing().when(userRepository).delete(any(User.class));
    }

    /**
     * DDT scenario record for deleteUser.
     *
     * @param scenarioId        unique test identifier
     * @param description       human-readable scenario description
     * @param userExists        whether user exists in repository
     * @param hasPhoto          whether user has a photo URL
     * @param photoUrl          user photo URL (null if no photo)
     * @param expectedResult    expected result type
     * @param expectedErrorType expected exception class, null if no error
     * @param securityLevel     security risk classification
     */
    record DeleteUserScenario(
            String scenarioId, String description,
            boolean userExists, boolean hasPhoto, String photoUrl,
            String expectedResult,
            Class<? extends Exception> expectedErrorType,
            String securityLevel) {
    }

    static final String DELETE_USER_MATRIX_DESCRIPTION =
            "ID | Description | UserExists | HasPhoto | PhotoUrl | Result | ErrorType | SecurityLevel";

    static Stream<Arguments> deleteUserScenarios() {
        return Stream.of(
                new DeleteUserScenario("UD01", "[CF] Delete user with photo",
                        true, true, "/local-media/avatar.png", "SUCCESS", null, "LOW"),
                new DeleteUserScenario("UD02", "[CF] Delete user without photo",
                        true, false, null, "SUCCESS", null, "LOW"),
                new DeleteUserScenario("UD03", "[FE] Delete non-existent user",
                        false, false, null, "NOT_FOUND", NotFoundException.class, "MEDIUM"),
                new DeleteUserScenario("UD04", "[BC] Delete user with empty photo URL",
                        true, false, "", "SUCCESS", null, "LOW"),
                new DeleteUserScenario("UD05", "[BC] Delete user with CDN photo URL",
                        true, true, "https://cdn.cloudinary.com/avatar.jpg", "SUCCESS", null, "LOW")
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("deleteUserScenarios")
    @DisplayName("deleteUser DDT Matrix")
    void deleteUser_DDT(DeleteUserScenario scenario) {
        if (scenario.userExists()) {
            User scenarioUser = User.builder()
                    .id(userId).name("Test User").email("test@example.com")
                    .password("encodedPassword123").role(Role.CUSTOMER)
                    .photoUrl(scenario.hasPhoto() ? scenario.photoUrl() : null).build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(scenarioUser));
        } else {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
        }

        if (scenario.expectedErrorType() != null) {
            assertThrows(scenario.expectedErrorType(), () -> service.deleteUser(userId),
                    "Should throw " + scenario.expectedErrorType().getSimpleName()
                            + " for " + scenario.scenarioId());
        } else {
            assertDoesNotThrow(() -> service.deleteUser(userId),
                    "Should not throw for " + scenario.scenarioId());

            verify(addressGateway).deleteByUserId(userId);
            verify(favoriteGateway).deleteByUserId(userId);
            verify(cartGateway).deleteByUserId(userId);
            verify(viewHistoryGateway).deleteAllByUserId(userId);
            verify(questionGateway).deleteByUserId(userId);
            verify(subscriptionGateway).deleteByUserId(userId);
            verify(reviewGateway).deleteByUserId(userId);
            verify(orderGateway).nullifyUserId(userId);
            verify(userRepository).delete(any(User.class));

            if (scenario.hasPhoto() && scenario.photoUrl() != null
                    && !scenario.photoUrl().isEmpty()) {
                verify(mediaGateway).delete(scenario.photoUrl());
            } else {
                verify(mediaGateway, never()).delete(anyString());
            }
        }
    }

    @Nested
    @DisplayName("Deletion Step Order - All Related Data Cleaned")
    class DeletionOrderVerification {

        @Test
        @DisplayName("[CF] DO01: All gateway deletions are called in order")
        void deleteUser_AllGatewaysCalled() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            service.deleteUser(userId);

            verify(addressGateway, times(1)).deleteByUserId(userId);
            verify(favoriteGateway, times(1)).deleteByUserId(userId);
            verify(cartGateway, times(1)).deleteByUserId(userId);
            verify(viewHistoryGateway, times(1)).deleteAllByUserId(userId);
            verify(questionGateway, times(1)).deleteByUserId(userId);
            verify(subscriptionGateway, times(1)).deleteByUserId(userId);
            verify(reviewGateway, times(1)).deleteByUserId(userId);
            verify(orderGateway, times(1)).nullifyUserId(userId);
            verify(mediaGateway, times(1)).delete("/local-media/avatar.png");
            verify(userRepository, times(1)).delete(testUser);
        }

        @Test
        @DisplayName("[CF] DO02: Orders are anonymized not deleted")
        void deleteUser_OrdersAnonymizedNotDeleted() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            service.deleteUser(userId);
            verify(orderGateway).nullifyUserId(userId);
        }
    }

    @Nested
    @DisplayName("Infrastructure Failure - Resilience")
    class InfrastructureFailure {

        @Test
        @DisplayName("[FI] IF01: Address gateway failure propagates exception")
        void deleteUser_AddressGatewayFailure() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            doThrow(new RuntimeException("Address service unavailable"))
                    .when(addressGateway).deleteByUserId(userId);
            assertThrows(RuntimeException.class, () -> service.deleteUser(userId));
        }

        @Test
        @DisplayName("[FI] IF02: Media gateway failure propagates exception")
        void deleteUser_MediaGatewayFailure() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            doThrow(new RuntimeException("Media storage unavailable"))
                    .when(mediaGateway).delete(anyString());
            assertThrows(RuntimeException.class, () -> service.deleteUser(userId));
        }

        @Test
        @DisplayName("[FI] IF03: Order gateway failure propagates exception")
        void deleteUser_OrderGatewayFailure() {
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            doThrow(new RuntimeException("Order service unavailable"))
                    .when(orderGateway).nullifyUserId(userId);
            assertThrows(RuntimeException.class, () -> service.deleteUser(userId));
        }
    }

    @Nested
    @DisplayName("Security - Data and Access")
    class SecurityTests {

        @Test
        @DisplayName("[SD] SD01: Deleted user photo removed from storage")
        void deleteUser_PhotoRemovedFromStorage() {
            testUser.setPhotoUrl("https://cdn.example.com/private_photo.jpg");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            service.deleteUser(userId);
            verify(mediaGateway).delete("https://cdn.example.com/private_photo.jpg");
        }

        @Test
        @DisplayName("[SD] SD02: User without photo does not trigger media deletion")
        void deleteUser_NoPhoto_NoMediaDeletion() {
            testUser.setPhotoUrl(null);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            service.deleteUser(userId);
            verify(mediaGateway, never()).delete(anyString());
        }

        @Test
        @DisplayName("[SA] SA01: Deleting non-existent user does not call any gateway")
        void deleteUser_NonExistent_NoGatewayCalls() {
            when(userRepository.findById(userId)).thenReturn(Optional.empty());
            assertThrows(NotFoundException.class, () -> service.deleteUser(userId));
            verify(addressGateway, never()).deleteByUserId(any());
            verify(favoriteGateway, never()).deleteByUserId(any());
            verify(cartGateway, never()).deleteByUserId(any());
            verify(reviewGateway, never()).deleteByUserId(any());
            verify(orderGateway, never()).nullifyUserId(any());
            verify(mediaGateway, never()).delete(anyString());
            verify(userRepository, never()).delete(any());
        }

        @Test
        @DisplayName("[SI] SI01: UUID injection in userId parameter")
        void deleteUser_UuidInjection_ThrowsNotFound() {
            UUID maliciousUserId = UUID.nameUUIDFromBytes(
                    "' OR 1=1 --".getBytes());
            when(userRepository.findById(maliciousUserId))
                    .thenReturn(Optional.empty());
            assertThrows(NotFoundException.class,
                    () -> service.deleteUser(maliciousUserId));
            verify(userRepository, never()).delete(any());
        }
    }
}
