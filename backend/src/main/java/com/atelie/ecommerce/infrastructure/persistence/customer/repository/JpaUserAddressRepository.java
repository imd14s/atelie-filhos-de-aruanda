package com.atelie.ecommerce.infrastructure.persistence.customer.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;

@Repository
public interface JpaUserAddressRepository extends JpaRepository<UserAddressEntity, UUID> {
    List<UserAddressEntity> findByUserId(UUID userId);

    List<UserAddressEntity> findByUserIdAndIsDefaultTrue(UUID userId);

    Optional<UserAddressEntity> findFirstByUserIdOrderByIsDefaultDescCreatedAtDesc(UUID userId);

    void deleteAllByUserId(UUID userId);

}
