package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.domain.auth.UserRepository;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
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

    @InjectMocks
    private UserDeletionService service;

    @Test
    void deleteUser_ExistingUser_DeletesAllData() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .name("Test User")
                .email("test@example.com")
                .photoUrl("/local-media/avatar.png")
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        doNothing().when(addressGateway).deleteByUserId(userId);
        doNothing().when(favoriteGateway).deleteByUserId(userId);
        doNothing().when(cartGateway).deleteByUserId(userId);
        doNothing().when(viewHistoryGateway).deleteAllByUserId(userId);
        doNothing().when(questionGateway).deleteByUserId(userId);
        doNothing().when(subscriptionGateway).deleteByUserId(userId);
        doNothing().when(reviewGateway).deleteByUserId(userId);
        doNothing().when(orderGateway).nullifyUserId(userId);
        doNothing().when(mediaGateway).delete("/local-media/avatar.png");
        doNothing().when(userRepository).delete(user);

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
        verify(userRepository, times(1)).delete(user);
    }

    @Test
    void deleteUser_NonExistingUser_ThrowsNotFoundException() {
        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.deleteUser(userId));
    }

    @Test
    void deleteUser_UserWithNoPhoto_SkipsMediaDeletion() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .name("Test User")
                .email("test@example.com")
                .photoUrl(null)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        doNothing().when(addressGateway).deleteByUserId(userId);
        doNothing().when(favoriteGateway).deleteByUserId(userId);
        doNothing().when(cartGateway).deleteByUserId(userId);
        doNothing().when(viewHistoryGateway).deleteAllByUserId(userId);
        doNothing().when(questionGateway).deleteByUserId(userId);
        doNothing().when(subscriptionGateway).deleteByUserId(userId);
        doNothing().when(reviewGateway).deleteByUserId(userId);
        doNothing().when(orderGateway).nullifyUserId(userId);
        doNothing().when(userRepository).delete(user);

        service.deleteUser(userId);

        verify(mediaGateway, never()).delete(anyString());
    }
}