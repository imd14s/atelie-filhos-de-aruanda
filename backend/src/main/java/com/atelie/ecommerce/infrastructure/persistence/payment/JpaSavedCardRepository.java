package com.atelie.ecommerce.infrastructure.persistence.payment;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.payment.entity.SavedCardEntity;

/**
 * JPA repository for the saved_cards table.
 * Tracks credit cards saved exclusively through the Ateliê system,
 * filtering out cards inherited from other Mercado Pago integrations.
 */
@Repository
public interface JpaSavedCardRepository extends JpaRepository<SavedCardEntity, UUID> {

    /**
     * Finds all locally tracked cards for a given user.
     *
     * @param userId the internal user UUID
     * @return list of SavedCardEntity records
     */
    List<SavedCardEntity> findByUserId(UUID userId);

    /**
     * Finds a locally tracked card by user and gateway card ID.
     *
     * @param userId the internal user UUID
     * @param gatewayCardId the card ID from the payment gateway (Mercado Pago)
     * @return the matching SavedCardEntity, or empty
     */
    java.util.Optional<SavedCardEntity> findByUserIdAndGatewayCardId(UUID userId, String gatewayCardId);

    /**
     * Deletes a locally tracked card by user and gateway card ID.
     *
     * @param userId the internal user UUID
     * @param gatewayCardId the card ID from the payment gateway (Mercado Pago)
     */
    @Modifying
    void deleteByUserIdAndGatewayCardId(UUID userId, String gatewayCardId);
}
