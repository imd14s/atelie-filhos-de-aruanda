package com.atelie.ecommerce.application.service.subscription;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionUserResponse;
import com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionsPageResponse;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

/**
 * Service for admin operations related to active subscriptions.
 * Provides paginated listing of users with active subscriptions.
 */
@Service
@RequiredArgsConstructor
public class AdminActiveSubscriptionsService {

    private final JpaSubscriptionRepository subscriptionRepository;

    /**
     * Lists all users with active subscriptions with pagination support.
     * 
     * @param page the page number (0-based)
     * @param size the page size
     * @return paginated response with user subscription details
     */
    @Transactional(readOnly = true)
    public ActiveSubscriptionsPageResponse getActiveSubscriptions(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<Object[]> results = subscriptionRepository.findActiveSubscriptionsWithUserAndAddress(pageable);
        
        Page<ActiveSubscriptionUserResponse> mappedPage = results.map(this::mapToResponse);
        
        return new ActiveSubscriptionsPageResponse(
            mappedPage.getContent(),
            mappedPage.getNumber(),
            mappedPage.getSize(),
            mappedPage.getTotalElements(),
            mappedPage.getTotalPages(),
            mappedPage.isFirst(),
            mappedPage.isLast()
        );
    }

    /**
     * Maps raw query result to response DTO.
     * 
     * @param row the raw result from JPQL query
     * @return the mapped response
     */
    private ActiveSubscriptionUserResponse mapToResponse(Object[] row) {
        var subscription = (com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity) row[0];
        var user = (com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity) row[1];
        var address = row[2] != null 
            ? (com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity) row[2] 
            : null;
        
        ActiveSubscriptionUserResponse.UserAddressResponse addressResponse = null;
        if (address != null) {
            addressResponse = new ActiveSubscriptionUserResponse.UserAddressResponse(
                address.getStreet(),
                address.getNumber(),
                address.getComplement(),
                address.getNeighborhood(),
                address.getCity(),
                address.getState(),
                address.getZipCode()
            );
        }
        
        return new ActiveSubscriptionUserResponse(
            subscription.getId(),
            user.getName(),
            user.getEmail(),
            user.getDocument(),
            user.getCellphone(),
            subscription.getPlanName(),
            subscription.getFrequency(),
            subscription.getStatus(),
            addressResponse
        );
    }
}
