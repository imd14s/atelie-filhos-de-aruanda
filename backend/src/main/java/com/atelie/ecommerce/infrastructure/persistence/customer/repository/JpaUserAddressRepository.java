package com.atelie.ecommerce.infrastructure.persistence.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;

@Repository
public interface JpaUserAddressRepository extends JpaRepository<UserAddressEntity, UUID> {
    List<UserAddressEntity> findByUser_UserId(UUID userId);

    List<UserAddressEntity> findByUser_UserIdAndIsDefaultTrue(UUID userId);

    Optional<UserAddressEntity> findFirstByUser_UserIdOrderByIsDefaultDescCreatedAtDesc(UUID userId);

    void deleteAllByUser_UserId(UUID userId);

    // Compatibility aliases
    default List<UserAddressEntity> findByUserId(UUID userId) {
        return findByUser_UserId(userId);
    }

    default List<UserAddressEntity> findByUserIdAndIsDefaultTrue(UUID userId) {
        return findByUser_UserIdAndIsDefaultTrue(userId);
    }

    default Optional<UserAddressEntity> findFirstByUserIdOrderByIsDefaultDescCreatedAtDesc(UUID userId) {
        return findFirstByUser_UserIdOrderByIsDefaultDescCreatedAtDesc(userId);
    }

    default void deleteAllByUserId(UUID userId) {
        deleteAllByUser_UserId(userId);
    }
}
